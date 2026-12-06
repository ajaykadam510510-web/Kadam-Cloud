package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import com.example.data.model.CameraUploadSettings
import com.example.data.model.CloudFolder
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamFolderGold
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary

@Composable
fun CameraUploadsDetailView(
    settings: CameraUploadSettings,
    folders: List<CloudFolder>,
    pauseReason: String? = null,
    activeUploadsCount: Int = 0,
    onToggleEnabled: (Boolean) -> Unit,
    onSetHowToUpload: (String) -> Unit,
    onSetChargingOnly: (Boolean) -> Unit,
    onSetFileType: (String) -> Unit,
    onSetIncludeLocation: (Boolean) -> Unit,
    onSetVideoQuality: (String) -> Unit,
    onSetKeepDeviceNames: (Boolean) -> Unit,
    onPickLocalCameraFolder: () -> Unit,
    onSelectRemoteFolder: (CloudFolder?) -> Unit,
    onPickSecondaryMediaFolder: () -> Unit,
    onClearSecondaryMediaFolder: () -> Unit,
    onRunBackupNow: () -> Unit = {},
    onPickMediaToUpload: () -> Unit = {}
) {
    var showHowToUploadDialog by remember { mutableStateOf(false) }
    var showFileTypeDialog by remember { mutableStateOf(false) }
    var showVideoQualityDialog by remember { mutableStateOf(false) }
    var showRemoteFolderDialog by remember { mutableStateOf(false) }
    var showSecondaryActionDialog by remember { mutableStateOf(false) }

    val hasLinkedFolder = !settings.localCameraFolderUri.isNullOrBlank() ||
        !settings.secondaryMediaFolderUri.isNullOrBlank()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Camera uploads toggle
        item {
            CameraUploadSwitchRow(
                title = "Camera uploads",
                subtitle = null,
                checked = settings.enabled,
                onCheckedChange = { checked ->
                    onToggleEnabled(checked)
                    if (checked && !hasLinkedFolder) {
                        onPickLocalCameraFolder()
                    }
                },
                testTag = "camera_uploads_master_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }

        if (settings.enabled) {
            item {
                Surface(
                    color = KadamSurfaceCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = if (!hasLinkedFolder || !pauseReason.isNullOrBlank()) KadamRed else KadamFolderGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = when {
                                    !hasLinkedFolder -> "Select your camera folder"
                                    activeUploadsCount > 0 -> "Uploading $activeUploadsCount item(s)..."
                                    !pauseReason.isNullOrBlank() -> "Camera uploads paused"
                                    else -> "Camera uploads active"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = KadamTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                !hasLinkedFolder ->
                                    "Choose your device DCIM / Camera folder so photos and videos upload automatically, or pick photos/videos manually."
                                !pauseReason.isNullOrBlank() -> pauseReason
                                else ->
                                    "Backing up ${settings.localCameraFolderPath} to \"${settings.remoteCameraFolderName}\"."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = KadamTextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!hasLinkedFolder) {
                                Button(
                                    onClick = onPickLocalCameraFolder,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KadamRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("camera_select_folder_cta")
                                ) {
                                    Text("Select DCIM folder")
                                }
                            } else {
                                Button(
                                    onClick = onRunBackupNow,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KadamRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("camera_backup_now_button")
                                ) {
                                    Text("Back up now")
                                }
                            }
                            OutlinedButton(
                                onClick = onPickMediaToUpload,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("camera_pick_media_button")
                            ) {
                                Text("Upload media", color = KadamTextPrimary)
                            }
                        }
                    }
                }
                HorizontalDivider(color = KadamDivider)
            }
        }

        // 2. How to upload
        item {
            CameraUploadActionRow(
                title = "How to upload",
                subtitle = settings.howToUpload,
                onClick = { showHowToUploadDialog = true },
                testTag = "camera_uploads_how_to_upload"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 3. Upload only while charging
        item {
            CameraUploadSwitchRow(
                title = "Upload only while charging",
                subtitle = "Uploads will be paused until you start charging your device. Uploads will still remain paused if your battery is below 20%.",
                checked = settings.uploadOnlyWhileCharging,
                onCheckedChange = onSetChargingOnly,
                testTag = "camera_uploads_charging_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 4. File upload
        item {
            CameraUploadActionRow(
                title = "File upload",
                subtitle = settings.fileUploadType,
                onClick = { showFileTypeDialog = true },
                testTag = "camera_uploads_file_type"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 5. Include location tags
        item {
            CameraUploadSwitchRow(
                title = "Include location tags",
                subtitle = "If enabled, location information will be included with your pictures. Please be careful when sharing them.",
                checked = settings.includeLocationTags,
                onCheckedChange = onSetIncludeLocation,
                testTag = "camera_uploads_location_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 6. Video quality
        item {
            CameraUploadActionRow(
                title = "Video quality",
                subtitle = settings.videoQuality,
                onClick = { showVideoQualityDialog = true },
                testTag = "camera_uploads_video_quality"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 7. Keep file names as in the device
        item {
            CameraUploadSwitchRow(
                title = "Keep file names as in the device",
                subtitle = null,
                checked = settings.keepDeviceFileNames,
                onCheckedChange = onSetKeepDeviceNames,
                testTag = "camera_uploads_keep_names_switch"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 8. Local camera folder
        item {
            CameraUploadActionRow(
                title = "Local camera folder",
                subtitle = settings.localCameraFolderPath,
                onClick = onPickLocalCameraFolder,
                testTag = "camera_uploads_local_folder"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 9. Kadam Cloud Camera uploads folder
        item {
            CameraUploadActionRow(
                title = "Kadam Cloud Camera uploads folder",
                subtitle = settings.remoteCameraFolderName,
                onClick = { showRemoteFolderDialog = true },
                testTag = "camera_uploads_remote_folder"
            )
            HorizontalDivider(color = KadamDivider)
        }

        // 10. Enable secondary media uploads
        item {
            CameraUploadActionRow(
                title = "Enable secondary media uploads",
                subtitle = settings.secondaryMediaFolderLabel,
                onClick = {
                    if (settings.secondaryMediaFolderUri.isNullOrBlank()) {
                        onPickSecondaryMediaFolder()
                    } else {
                        showSecondaryActionDialog = true
                    }
                },
                testTag = "camera_uploads_secondary_media"
            )
            HorizontalDivider(color = KadamDivider)
        }
    }

    if (showHowToUploadDialog) {
        SingleChoiceOptionDialog(
            title = "How to upload",
            options = listOf("Wi-Fi only", "Wi-Fi and mobile data"),
            selected = settings.howToUpload,
            onSelect = {
                onSetHowToUpload(it)
                showHowToUploadDialog = false
            },
            onDismiss = { showHowToUploadDialog = false }
        )
    }

    if (showFileTypeDialog) {
        SingleChoiceOptionDialog(
            title = "File upload",
            options = listOf("Photos and videos", "Photos only"),
            selected = settings.fileUploadType,
            onSelect = {
                onSetFileType(it)
                showFileTypeDialog = false
            },
            onDismiss = { showFileTypeDialog = false }
        )
    }

    if (showVideoQualityDialog) {
        SingleChoiceOptionDialog(
            title = "Video quality",
            options = listOf("Original", "Compressed"),
            selected = settings.videoQuality,
            onSelect = {
                onSetVideoQuality(it)
                showVideoQualityDialog = false
            },
            onDismiss = { showVideoQualityDialog = false }
        )
    }

    if (showRemoteFolderDialog) {
        AlertDialog(
            onDismissRequest = { showRemoteFolderDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Kadam Cloud Camera uploads folder", color = KadamTextPrimary) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectRemoteFolder(null)
                                    showRemoteFolderDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = KadamFolderGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Camera uploads (Default)", color = KadamTextPrimary)
                        }
                    }
                    items(folders, key = { it.id }) { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectRemoteFolder(folder)
                                    showRemoteFolderDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = KadamFolderGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(folder.name, color = KadamTextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRemoteFolderDialog = false }) {
                    Text("Close", color = KadamRed)
                }
            }
        )
    }

    if (showSecondaryActionDialog) {
        AlertDialog(
            onDismissRequest = { showSecondaryActionDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Secondary media uploads", color = KadamTextPrimary) },
            text = {
                Text(
                    text = "Current folder: ${settings.secondaryMediaFolderLabel ?: "Selected folder"}",
                    color = KadamTextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showSecondaryActionDialog = false
                    onPickSecondaryMediaFolder()
                }) {
                    Text("Change folder", color = KadamTextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSecondaryActionDialog = false
                    onClearSecondaryMediaFolder()
                }) {
                    Text("Disable", color = KadamRed)
                }
            }
        )
    }
}

@Composable
private fun CameraUploadActionRow(
    title: String,
    subtitle: String?,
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
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                color = KadamTextSecondary
            )
        }
    }
}

@Composable
private fun CameraUploadSwitchRow(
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
private fun SingleChoiceOptionDialog(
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
