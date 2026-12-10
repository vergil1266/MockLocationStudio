package de.mocklocationstudio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import de.mocklocationstudio.app.R
import de.mocklocationstudio.app.simulation.GeoPoint
import de.mocklocationstudio.app.simulation.PresetRoutes
import de.mocklocationstudio.app.simulation.SimulationConfig
import de.mocklocationstudio.app.simulation.SimulationRoute
import de.mocklocationstudio.app.simulation.SimulationSnapshot
import de.mocklocationstudio.app.simulation.SimulationStatus
import de.mocklocationstudio.app.util.DeviceChecks
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    snapshot: SimulationSnapshot,
    checks: DeviceChecks,
    versionName: String,
    onStart: (SimulationConfig) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRefreshChecks: () -> Unit
) {
    var selectedRouteId by rememberSaveable { mutableStateOf(snapshot.config.route.id) }
    var customRoute by remember {
        mutableStateOf<SimulationRoute?>(if (snapshot.config.route.id == "custom") snapshot.config.route else null)
    }
    var customCenter by remember { mutableStateOf(customCenterOf(customRoute)) }
    var speedKmh by rememberSaveable { mutableFloatStateOf(snapshot.config.speedKmh.toFloat().coerceIn(5f, 50f)) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val selectedRoute = when {
        selectedRouteId == "custom" -> customRoute ?: PresetRoutes.default
        else -> PresetRoutes.byId(selectedRouteId) ?: PresetRoutes.default
    }
    val active = snapshot.isActive
    val selectedForDisplay = if (active) snapshot.config.route else selectedRoute

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.screen_title),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("screen_title")
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("main_screen"),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.screen_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                StatusCard(snapshot = snapshot, selectedRoute = selectedForDisplay)
            }
            item {
                ControlCard(
                    snapshot = snapshot,
                    selectedRoute = selectedRoute,
                    active = active,
                    speedKmh = speedKmh,
                    onSpeedChange = { speedKmh = it },
                    onRouteSelected = { route ->
                        selectedRouteId = route.id
                        if (route.id == "custom") customRoute = route
                    },
                    onCustomRouteRequested = { showCustomDialog = true },
                    onStart = { onStart(SimulationConfig(selectedRoute, speedKmh.toDouble())) },
                    onPause = onPause,
                    onResume = onResume,
                    onStop = onStop
                )
            }
            item {
                SetupCard(
                    checks = checks,
                    onOpenDeveloperOptions = onOpenDeveloperOptions,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onOpenAppSettings = onOpenAppSettings,
                    onRequestBatteryExemption = onRequestBatteryExemption,
                    onRequestPermissions = onRequestPermissions,
                    onRefreshChecks = onRefreshChecks
                )
            }
            item {
                SamsungCard(
                    onOpenBatterySettings = onOpenBatterySettings,
                    onOpenAppSettings = onOpenAppSettings
                )
            }
            item {
                PrivacyCard()
            }
            item {
                Text(
                    text = stringResource(R.string.version_label, versionName),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showCustomDialog) {
        CustomCoordinateDialog(
            initialLatitude = customCenter?.let {
                String.format(Locale.US, "%.6f", it.latitude)
            } ?: "52.5200",
            initialLongitude = customCenter?.let {
                String.format(Locale.US, "%.6f", it.longitude)
            } ?: "13.4050",
            onDismiss = { showCustomDialog = false },
            onApply = { center ->
                val route = PresetRoutes.customAround(center)
                customCenter = center
                customRoute = route
                selectedRouteId = "custom"
                showCustomDialog = false
            }
        )
    }
}

private fun customCenterOf(route: SimulationRoute?): GeoPoint? {
    if (route == null || route.id != "custom") return null
    val points = if (route.points.size > 1) route.points.dropLast(1) else route.points
    if (points.isEmpty()) return null
    return GeoPoint(
        latitude = points.map { it.latitude }.average(),
        longitude = points.map { it.longitude }.average()
    )
}

@Composable
private fun StatusCard(snapshot: SimulationSnapshot, selectedRoute: SimulationRoute) {
    val statusText = when (snapshot.status) {
        SimulationStatus.IDLE -> stringResource(R.string.status_idle)
        SimulationStatus.STARTING -> stringResource(R.string.notification_title_starting)
        SimulationStatus.RUNNING -> stringResource(R.string.status_running)
        SimulationStatus.PAUSED -> if (snapshot.interrupted) {
            stringResource(R.string.status_interrupted)
        } else {
            stringResource(R.string.status_paused)
        }
        SimulationStatus.ERROR -> stringResource(R.string.status_error)
    }
    val statusHint = when (snapshot.status) {
        SimulationStatus.IDLE -> stringResource(R.string.status_ready_hint)
        SimulationStatus.STARTING -> stringResource(R.string.notification_text_starting)
        SimulationStatus.RUNNING -> stringResource(R.string.status_running_hint)
        SimulationStatus.PAUSED -> stringResource(R.string.status_paused_hint)
        SimulationStatus.ERROR -> stringResource(R.string.status_error_hint)
    }
    val statusTint = when (snapshot.status) {
        SimulationStatus.RUNNING -> Color(0xFF10B981)
        SimulationStatus.STARTING -> MaterialTheme.colorScheme.primary
        SimulationStatus.PAUSED -> Color(0xFFF59E0B)
        SimulationStatus.ERROR -> MaterialTheme.colorScheme.error
        SimulationStatus.IDLE -> MaterialTheme.colorScheme.outline
    }
    val point = snapshot.point ?: selectedRoute.points.first()
    val total = snapshot.totalMeters

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(statusTint)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("status_title")
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = snapshot.config.route.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = statusHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (snapshot.status == SimulationStatus.ERROR && snapshot.errorMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = snapshot.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metric(
                    label = stringResource(R.string.status_position_label),
                    value = stringResource(
                        R.string.status_coordinates,
                        point.latitude,
                        point.longitude
                    )
                )
                Metric(
                    label = stringResource(R.string.status_progress_label),
                    value = stringResource(
                        R.string.status_distance,
                        snapshot.distanceMeters,
                        total
                    )
                )
            }
            if (total > 0.0) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { snapshot.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ControlCard(
    snapshot: SimulationSnapshot,
    selectedRoute: SimulationRoute,
    active: Boolean,
    speedKmh: Float,
    onSpeedChange: (Float) -> Unit,
    onRouteSelected: (SimulationRoute) -> Unit,
    onCustomRouteRequested: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Card(shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.section_route),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            RouteSelector(
                selectedRoute = selectedRoute,
                enabled = !active,
                onRouteSelected = onRouteSelected,
                onCustomRouteRequested = onCustomRouteRequested
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.speed_label, speedKmh),
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = speedKmh,
                onValueChange = onSpeedChange,
                valueRange = 5f..50f,
                steps = 8,
                enabled = !active,
                modifier = Modifier.testTag("speed_slider")
            )
            Text(
                text = stringResource(R.string.interval_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.section_actions),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            when (snapshot.status) {
                SimulationStatus.IDLE, SimulationStatus.ERROR -> {
                    Button(
                        onClick = onStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.button_start))
                    }
                }
                SimulationStatus.STARTING -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.notification_text_starting))
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stop_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.button_stop))
                    }
                }
                SimulationStatus.RUNNING -> {
                    FilledTonalButton(
                        onClick = onPause,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.button_pause))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stop_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.button_stop))
                    }
                }
                SimulationStatus.PAUSED -> {
                    Button(
                        onClick = onResume,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resume_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.button_resume))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stop_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.button_stop))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouteSelector(
    selectedRoute: SimulationRoute,
    enabled: Boolean,
    onRouteSelected: (SimulationRoute) -> Unit,
    onCustomRouteRequested: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedRoute.displayName,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(stringResource(R.string.route_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("route_selector")
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            PresetRoutes.builtIn.forEach { route ->
                DropdownMenuItem(
                    text = { Text(route.displayName) },
                    onClick = {
                        onRouteSelected(route)
                        expanded = false
                    }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.route_custom)) },
                onClick = {
                    expanded = false
                    onCustomRouteRequested()
                }
            )
        }
    }
}

@Composable
private fun SetupCard(
    checks: DeviceChecks,
    onOpenDeveloperOptions: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRefreshChecks: () -> Unit
) {
    Card(shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.section_setup),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefreshChecks) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.setup_refresh_description)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            SetupRow(
                ok = checks.mockLocationAllowed,
                title = stringResource(R.string.setup_mock_title),
                detail = if (checks.mockLocationAllowed) {
                    stringResource(R.string.setup_mock_ok)
                } else {
                    stringResource(R.string.setup_mock_missing)
                },
                actionLabel = if (checks.mockLocationAllowed) null else stringResource(R.string.setup_open_developer),
                onAction = onOpenDeveloperOptions
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SetupRow(
                ok = checks.fineLocationGranted,
                title = stringResource(R.string.setup_location_title),
                detail = if (checks.fineLocationGranted) {
                    stringResource(R.string.setup_location_ok)
                } else {
                    stringResource(R.string.setup_location_missing)
                },
                actionLabel = if (checks.fineLocationGranted) null else stringResource(R.string.dialog_grant),
                onAction = onRequestPermissions
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SetupRow(
                ok = checks.notificationsGranted,
                title = stringResource(R.string.setup_notification_title),
                detail = if (checks.notificationsGranted) {
                    stringResource(R.string.setup_notification_ok)
                } else {
                    stringResource(R.string.setup_notification_missing)
                },
                actionLabel = if (checks.notificationsGranted) null else stringResource(R.string.notification_settings),
                onAction = onOpenNotificationSettings
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SetupRow(
                ok = checks.batteryUnrestricted,
                title = stringResource(R.string.setup_battery_title),
                detail = if (checks.batteryUnrestricted) {
                    stringResource(R.string.setup_battery_ok)
                } else {
                    stringResource(R.string.setup_battery_missing)
                },
                actionLabel = if (checks.batteryUnrestricted) null else stringResource(R.string.battery_exemption_request),
                onAction = onRequestBatteryExemption
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onOpenAppSettings) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.setup_open_app_settings))
            }
        }
    }
}

@Composable
private fun SetupRow(
    ok: Boolean,
    title: String,
    detail: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (ok) Color(0xFF10B981) else Color(0xFFF59E0B),
            modifier = Modifier
                .size(20.dp)
                .padding(top = 2.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null) {
                TextButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun SamsungCard(
    onOpenBatterySettings: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.samsung_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.samsung_text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Row {
                TextButton(onClick = onOpenBatterySettings) {
                    Text(stringResource(R.string.samsung_open_battery))
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onOpenAppSettings) {
                    Text(stringResource(R.string.samsung_open_details))
                }
            }
        }
    }
}

@Composable
private fun PrivacyCard() {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = stringResource(R.string.app_privacy_title),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = stringResource(R.string.security_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CustomCoordinateDialog(
    initialLatitude: String,
    initialLongitude: String,
    onDismiss: () -> Unit,
    onApply: (GeoPoint) -> Unit
) {
    var latitudeText by remember { mutableStateOf(initialLatitude) }
    var longitudeText by remember { mutableStateOf(initialLongitude) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val invalidNumber = stringResource(R.string.route_custom_error)
    val invalidRange = stringResource(R.string.route_custom_range_error)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.route_custom_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.route_custom_help),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = latitudeText,
                    onValueChange = { latitudeText = it },
                    label = { Text(stringResource(R.string.route_custom_latitude)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = longitudeText,
                    onValueChange = { longitudeText = it },
                    label = { Text(stringResource(R.string.route_custom_longitude)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                if (errorText != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val latitude = latitudeText.replace(',', '.').toDoubleOrNull()
                    val longitude = longitudeText.replace(',', '.').toDoubleOrNull()
                    if (latitude == null || longitude == null) {
                        errorText = invalidNumber
                    } else {
                        runCatching { GeoPoint(latitude, longitude) }
                            .onSuccess(onApply)
                            .onFailure {
                                errorText = invalidRange
                            }
                    }
                }
            ) {
                Text(stringResource(R.string.button_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.button_cancel))
            }
        }
    )
}
