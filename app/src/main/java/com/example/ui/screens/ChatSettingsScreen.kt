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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.model.ChatSettings
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary

@Composable
fun ChatSettingsDetailView(
    settings: ChatSettings,
    onSetNotifications: (Boolean) -> Unit,
    onSetStatus: (String) -> Unit,
    onSetAutoAway: (Boolean) -> Unit,
    onSetAutoAwayDelay: (String) -> Unit,
    onSetStatusPersistence: (Boolean) -> Unit,
    onSetShowLastSeen: (Boolean) -> Unit,
    onSetImageQuality: (String) -> Unit,
    onSetVideoQuality: (String) -> Unit,
    onSetLinkPreviews: (Boolean) -> Unit
) {
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showInactivityDialog by remember { mutableStateOf(false) }
    var showImageQualityDialog by remember { mutableStateOf(false) }
    var showVideoQualityDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Chat notifications
        item {
            ChatActionRow(
                title = "Chat notifications",
                subtitle = if (settings.notificationsEnabled) "On" else "Off",
                onClick = { showNotificationsDialog = true },
                testTag = "chat_notifications_row"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 2. Set status
        item {
            ChatActionRow(
                title = "Set status",
                subtitle = settings.status,
                onClick = { showStatusDialog = true },
                testTag = "chat_set_status_row"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 3. Auto-away
        item {
            ChatSwitchRow(
                title = "Auto-away",
                subtitle = null,
                checked = settings.autoAway,
                onCheckedChange = onSetAutoAway,
                testTag = "chat_auto_away_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 4. Show me away after an inactivity of
        item {
            ChatActionRow(
                title = "Show me away after an inactivity of",
                subtitle = settings.autoAwayDelay,
                onClick = { showInactivityDialog = true },
                testTag = "chat_inactivity_delay_row"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 5. Status persistence
        item {
            ChatSwitchRow(
                title = "Status persistence",
                subtitle = "Always show selected status appearance, even when I disconnect",
                checked = settings.statusPersistence,
                onCheckedChange = onSetStatusPersistence,
                testTag = "chat_status_persistence_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 6. Show last seen
        item {
            ChatSwitchRow(
                title = "Show last seen",
                subtitle = "Allow your contacts to see the last time you were active on Kadam Cloud",
                checked = settings.showLastSeen,
                onCheckedChange = onSetShowLastSeen,
                testTag = "chat_show_last_seen_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 7. Image quality
        item {
            ChatActionRow(
                title = "Image quality",
                subtitle = settings.imageQuality,
                onClick = { showImageQualityDialog = true },
                testTag = "chat_image_quality_row"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 8. Video quality
        item {
            ChatActionRow(
                title = "Video quality",
                subtitle = settings.videoQuality,
                onClick = { showVideoQualityDialog = true },
                testTag = "chat_video_quality_row"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 9. Enable sent link previews
        item {
            ChatSwitchRow(
                title = "Enable sent link previews",
                subtitle = "Generates a preview of the links you send in chat. Note that retrieving these previews isn’t protected by zero-knowledge encryption.",
                checked = settings.linkPreviewsEnabled,
                onCheckedChange = onSetLinkPreviews,
                testTag = "chat_link_previews_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }
    }

    if (showNotificationsDialog) {
        ChatSingleChoiceDialog(
            title = "Chat notifications",
            options = listOf("On", "Off"),
            selected = if (settings.notificationsEnabled) "On" else "Off",
            onSelect = {
                onSetNotifications(it == "On")
                showNotificationsDialog = false
            },
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showStatusDialog) {
        ChatSingleChoiceDialog(
            title = "Set status",
            options = listOf("Online", "Away", "Busy", "Offline"),
            selected = settings.status,
            onSelect = {
                onSetStatus(it)
                showStatusDialog = false
            },
            onDismiss = { showStatusDialog = false }
        )
    }

    if (showInactivityDialog) {
        ChatSingleChoiceDialog(
            title = "Show me away after an inactivity of",
            options = listOf("1 minute", "5 minutes", "10 minutes", "15 minutes", "30 minutes"),
            selected = settings.autoAwayDelay,
            onSelect = {
                onSetAutoAwayDelay(it)
                showInactivityDialog = false
            },
            onDismiss = { showInactivityDialog = false }
        )
    }

    if (showImageQualityDialog) {
        ChatSingleChoiceDialog(
            title = "Image quality",
            options = listOf("Automatic", "High", "Medium", "Original"),
            selected = settings.imageQuality,
            onSelect = {
                onSetImageQuality(it)
                showImageQualityDialog = false
            },
            onDismiss = { showImageQualityDialog = false }
        )
    }

    if (showVideoQualityDialog) {
        ChatSingleChoiceDialog(
            title = "Video quality",
            options = listOf("High", "Medium", "Low", "Original"),
            selected = settings.videoQuality,
            onSelect = {
                onSetVideoQuality(it)
                showVideoQualityDialog = false
            },
            onDismiss = { showVideoQualityDialog = false }
        )
    }
}

@Composable
private fun ChatActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp)
            .testTag(testTag)
    ) {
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
}

@Composable
private fun ChatSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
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
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    ),
                    color = KadamTextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = {
                Icon(
                    imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Remove,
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

@Composable
private fun ChatSingleChoiceDialog(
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
