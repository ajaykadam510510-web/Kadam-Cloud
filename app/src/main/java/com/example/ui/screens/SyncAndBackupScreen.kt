package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SyncBackupSettings
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.util.FormatUtils

@Composable
fun SyncAndBackupDetailView(
    settings: SyncBackupSettings,
    debrisCacheBytes: Long,
    onRefreshCacheSize: () -> Unit,
    onSetConnectionType: (String) -> Unit,
    onSetBatteryUsage: (String) -> Unit,
    onSetPauseOnBatterySaver: (Boolean) -> Unit,
    onClearDebrisCache: () -> Unit
) {
    var showConnectionDialog by remember { mutableStateOf(false) }
    var showBatteryDialog by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshCacheSize()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground),
        contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
    ) {
        // 1. Connection type
        item {
            SyncArrowRow(
                title = "Connection type",
                subtitle = settings.connectionType,
                onClick = { showConnectionDialog = true },
                testTag = "sync_connection_type_row"
            )
        }

        // 2. Battery usage
        item {
            SyncArrowRow(
                title = "Battery usage",
                subtitle = settings.batteryUsage,
                onClick = { showBatteryDialog = true },
                testTag = "sync_battery_usage_row"
            )
        }

        // 3. Pause when battery saver is on
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSetPauseOnBatterySaver(!settings.pauseOnBatterySaver) }
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .testTag("sync_battery_saver_switch"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pause when battery saver is on",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = KadamTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
                    checked = settings.pauseOnBatterySaver,
                    onCheckedChange = onSetPauseOnBatterySaver,
                    thumbContent = {
                        Icon(
                            imageVector = if (settings.pauseOnBatterySaver) Icons.Filled.Check else Icons.Filled.Remove,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1F1F22),
                        checkedTrackColor = Color.White,
                        checkedIconColor = Color.White,
                        uncheckedThumbColor = Color(0xFF9A9A9E),
                        uncheckedTrackColor = KadamBackground,
                        uncheckedBorderColor = Color(0xFF9A9A9E),
                        uncheckedIconColor = KadamBackground
                    )
                )
            }
        }

        // 4. Clear .debris (local cache)
        item {
            SyncArrowRow(
                title = "Clear .debris (local cache)",
                subtitle = FormatUtils.formatBytes(debrisCacheBytes),
                onClick = {
                    if (debrisCacheBytes > 0L) {
                        showClearCacheConfirm = true
                    } else {
                        onClearDebrisCache()
                    }
                },
                testTag = "sync_clear_debris_row"
            )
        }
    }

    if (showConnectionDialog) {
        SyncSingleChoiceDialog(
            title = "Connection type",
            options = listOf("Wi-Fi or mobile data", "Wi-Fi only"),
            selected = settings.connectionType,
            onSelect = {
                onSetConnectionType(it)
                showConnectionDialog = false
            },
            onDismiss = { showConnectionDialog = false }
        )
    }

    if (showBatteryDialog) {
        SyncSingleChoiceDialog(
            title = "Battery usage",
            options = listOf(
                "Sync always",
                "Only while charging",
                "Pause when battery is below 20%"
            ),
            selected = settings.batteryUsage,
            onSelect = {
                onSetBatteryUsage(it)
                showBatteryDialog = false
            },
            onDismiss = { showBatteryDialog = false }
        )
    }

    if (showClearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Clear .debris (local cache)?", color = KadamTextPrimary) },
            text = {
                Text(
                    text = "This removes ${FormatUtils.formatBytes(debrisCacheBytes)} of temporary sync and preview cache files from this device. Your cloud files will not be affected.",
                    color = KadamTextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCacheConfirm = false
                        onClearDebrisCache()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) {
                    Text("Cancel", color = KadamTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SyncArrowRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = KadamTextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                color = KadamTextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = KadamTextSecondary
        )
    }
}

@Composable
private fun SyncSingleChoiceDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text(title, color = KadamTextPrimary) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected == option,
                            onClick = { onSelect(option) },
                            colors = RadioButtonDefaults.colors(selectedColor = KadamRed)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(option, color = KadamTextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KadamTextSecondary)
            }
        }
    )
}
