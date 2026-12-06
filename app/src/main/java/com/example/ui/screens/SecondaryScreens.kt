package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.SharedLink
import com.example.data.model.StorageBreakdown
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.data.model.TransferType
import com.example.data.remote.SupabaseConfig
import com.example.ui.KadamCloudUiState
import com.example.ui.components.FileListRow
import com.example.ui.components.FolderListRow
import com.example.ui.components.UserAvatarBadge
import com.example.ui.theme.FileBadgeAudio
import com.example.ui.theme.FileBadgeDoc
import com.example.ui.theme.FileBadgeGeneric
import com.example.ui.theme.FileBadgeVideo
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamFolderGold
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamStorageGreen
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamSurfaceElevated
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWhiteAction
import com.example.util.FormatUtils

@Composable
fun MenuDetailHost(
    destination: MenuDestination,
    uiState: KadamCloudUiState,
    storageBreakdown: StorageBreakdown,
    transfers: List<TransferTask>,
    cameraUploadsEnabled: Boolean,
    isGridMode: Boolean,
    offlineBytesUsed: Long,
    onBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit,
    onFolderClick: (CloudFolder) -> Unit,
    onFolderMoreClick: (CloudFolder) -> Unit,
    onAddContact: (String, String) -> Unit,
    onDeleteContact: (ContactItem) -> Unit,
    onRevokeLink: (SharedLink) -> Unit,
    onRetryTransfer: (String) -> Unit,
    onCancelTransfer: (String) -> Unit,
    onClearTransfers: () -> Unit,
    onRemoveOffline: (CloudFile) -> Unit,
    onRestoreFile: (CloudFile) -> Unit,
    onDeleteFileForever: (CloudFile) -> Unit,
    onRestoreFolder: (CloudFolder) -> Unit,
    onDeleteFolderForever: (CloudFolder) -> Unit,
    onEmptyBin: () -> Unit,
    onToggleCameraUploads: (Boolean) -> Unit,
    onToggleGridMode: () -> Unit,
    onClearCache: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val title = when (destination) {
        MenuDestination.PROFILE -> "Account"
        MenuDestination.UPGRADE -> "Kadam Cloud Plan"
        MenuDestination.STORAGE -> "Storage"
        MenuDestination.CONTACTS -> "Contacts"
        MenuDestination.ACHIEVEMENTS -> "Achievements"
        MenuDestination.SHARED_ITEMS -> "Shared items"
        MenuDestination.FAVOURITES -> "Favourites"
        MenuDestination.DEVICE_CENTRE -> "Device centre"
        MenuDestination.TRANSFERS -> "Transfers"
        MenuDestination.OFFLINE_FILES -> "Offline files"
        MenuDestination.RUBBISH_BIN -> "Rubbish bin"
        MenuDestination.SETTINGS -> "Settings"
        MenuDestination.NOTIFICATIONS -> "Activity"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = KadamTextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (destination == MenuDestination.RUBBISH_BIN &&
                (uiState.trashedFiles.isNotEmpty() || uiState.trashedFolders.isNotEmpty())
            ) {
                Text(
                    text = "Empty bin",
                    color = KadamRed,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clickable(onClick = onEmptyBin)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            if (destination == MenuDestination.TRANSFERS && transfers.isNotEmpty()) {
                Text(
                    text = "Clear done",
                    color = KadamTextSecondary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clickable(onClick = onClearTransfers)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        HorizontalDivider(color = KadamDivider)

        when (destination) {
            MenuDestination.STORAGE -> StorageDetailView(storageBreakdown, offlineBytesUsed, onClearCache)
            MenuDestination.TRANSFERS -> TransfersDetailView(transfers, onRetryTransfer, onCancelTransfer)
            MenuDestination.RUBBISH_BIN -> RubbishBinDetailView(
                trashedFolders = uiState.trashedFolders,
                trashedFiles = uiState.trashedFiles,
                onRestoreFolder = onRestoreFolder,
                onDeleteFolderForever = onDeleteFolderForever,
                onRestoreFile = onRestoreFile,
                onDeleteFileForever = onDeleteFileForever
            )
            MenuDestination.FAVOURITES -> FavouritesDetailView(
                favFolders = uiState.activeFolders.filter { it.isFavourite },
                favFiles = uiState.activeFiles.filter { it.isFavourite },
                signedUrls = uiState.signedUrls,
                onFolderClick = onFolderClick,
                onFolderMoreClick = onFolderMoreClick,
                onFileClick = onFileClick,
                onFileMoreClick = onFileMoreClick
            )
            MenuDestination.OFFLINE_FILES -> OfflineFilesDetailView(
                offlineFiles = uiState.activeFiles.filter { it.isOffline },
                signedUrls = uiState.signedUrls,
                onFileClick = onFileClick,
                onRemoveOffline = onRemoveOffline
            )
            MenuDestination.SHARED_ITEMS -> SharedItemsDetailView(
                links = uiState.sharedLinks,
                onRevokeLink = onRevokeLink,
                onShowMessage = onShowMessage
            )
            MenuDestination.CONTACTS -> ContactsDetailView(
                contacts = uiState.contacts,
                onAddContact = onAddContact,
                onDeleteContact = onDeleteContact
            )
            MenuDestination.ACHIEVEMENTS -> AchievementsDetailView(uiState)
            MenuDestination.DEVICE_CENTRE -> DeviceCentreDetailView(offlineBytesUsed, uiState.syncConfigs.size)
            MenuDestination.SETTINGS -> SettingsDetailView(
                cameraUploadsEnabled = cameraUploadsEnabled,
                isGridMode = isGridMode,
                onToggleCameraUploads = onToggleCameraUploads,
                onToggleGridMode = onToggleGridMode,
                onClearCache = onClearCache
            )
            MenuDestination.PROFILE -> ProfileDetailView(
                fullName = uiState.profile?.fullName ?: "",
                email = uiState.profile?.email ?: "",
                plan = uiState.profile?.plan ?: "Free",
                onUpdateName = onUpdateName
            )
            MenuDestination.UPGRADE -> UpgradePlanDetailView(storageBreakdown)
            MenuDestination.NOTIFICATIONS -> NotificationsDetailView(transfers, uiState.sharedLinks)
        }
    }
}

@Composable
private fun StorageDetailView(
    breakdown: StorageBreakdown,
    offlineBytes: Long,
    onClearCache: () -> Unit
) {
    val pct = if (breakdown.quotaBytes > 0) {
        (breakdown.totalUsedBytes.toFloat() / breakdown.quotaBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "${FormatUtils.formatBytes(breakdown.totalUsedBytes)} used of ${FormatUtils.formatBytes(breakdown.quotaBytes)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = KadamTextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = KadamStorageGreen,
                        trackColor = KadamSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${FormatUtils.formatBytes((breakdown.quotaBytes - breakdown.totalUsedBytes).coerceAtLeast(0L))} available",
                        style = MaterialTheme.typography.bodySmall,
                        color = KadamTextSecondary
                    )
                }
            }
        }
        item {
            StorageCategoryRow("Photos & Images", breakdown.imagesBytes, KadamRed)
            StorageCategoryRow("Videos", breakdown.videosBytes, FileBadgeVideo)
            StorageCategoryRow("Audio", breakdown.audioBytes, FileBadgeAudio)
            StorageCategoryRow("Documents", breakdown.documentsBytes, FileBadgeDoc)
            StorageCategoryRow("Other files", breakdown.otherBytes, FileBadgeGeneric)
            StorageCategoryRow("Rubbish bin", breakdown.trashBytes, KadamFolderGold)
            StorageCategoryRow("Downloaded offline on device", offlineBytes, KadamStorageGreen)
        }
        item {
            OutlinedButton(
                onClick = onClearCache,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear preview cache", color = KadamTextPrimary)
            }
        }
    }
}

@Composable
private fun StorageCategoryRow(label: String, bytes: Long, dotColor: Color) {
    Surface(
        color = KadamSurfaceCard,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = KadamTextPrimary, modifier = Modifier.weight(1f))
            Text(FormatUtils.formatBytes(bytes), style = MaterialTheme.typography.titleSmall, color = KadamTextSecondary)
        }
    }
}

@Composable
private fun TransfersDetailView(
    transfers: List<TransferTask>,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit
) {
    if (transfers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No active or recent transfers", color = KadamTextSecondary)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(transfers, key = { it.id }) { task ->
                Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (task.type == TransferType.UPLOAD) Icons.Filled.Upload else Icons.Filled.Download,
                                contentDescription = null,
                                tint = KadamRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KadamTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statusText = when (task.status) {
                                    TransferStatus.QUEUED -> "Queued"
                                    TransferStatus.IN_PROGRESS -> "${FormatUtils.formatBytes(task.transferredBytes)} / ${FormatUtils.formatBytes(task.totalBytes)}"
                                    TransferStatus.COMPLETED -> "Completed · ${FormatUtils.formatBytes(task.totalBytes)}"
                                    TransferStatus.FAILED -> task.errorMessage ?: "Transfer failed"
                                    TransferStatus.CANCELLED -> "Cancelled"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (task.status == TransferStatus.FAILED) KadamRed else KadamTextSecondary
                                )
                            }
                            when (task.status) {
                                TransferStatus.IN_PROGRESS, TransferStatus.QUEUED -> {
                                    IconButton(onClick = { onCancel(task.id) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = KadamTextSecondary)
                                    }
                                }
                                TransferStatus.FAILED, TransferStatus.CANCELLED -> {
                                    IconButton(onClick = { onRetry(task.id) }) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Retry", tint = KadamWhiteAction)
                                    }
                                }
                                TransferStatus.COMPLETED -> {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Done", tint = KadamStorageGreen)
                                }
                            }
                        }
                        if (task.status == TransferStatus.IN_PROGRESS || task.status == TransferStatus.QUEUED) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { task.progress },
                                color = KadamStorageGreen,
                                trackColor = KadamSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RubbishBinDetailView(
    trashedFolders: List<CloudFolder>,
    trashedFiles: List<CloudFile>,
    onRestoreFolder: (CloudFolder) -> Unit,
    onDeleteFolderForever: (CloudFolder) -> Unit,
    onRestoreFile: (CloudFile) -> Unit,
    onDeleteFileForever: (CloudFile) -> Unit
) {
    if (trashedFolders.isEmpty() && trashedFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Rubbish bin is empty", color = KadamTextSecondary)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(trashedFolders, key = { "tf_${it.id}" }) { folder ->
                Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = KadamFolderGold, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(folder.name, color = KadamTextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { onRestoreFolder(folder) }) {
                            Icon(Icons.Filled.Restore, contentDescription = "Restore", tint = KadamStorageGreen)
                        }
                        IconButton(onClick = { onDeleteFolderForever(folder) }) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = "Delete forever", tint = KadamRed)
                        }
                    }
                }
            }
            items(trashedFiles, key = { "tfl_${it.id}" }) { file ->
                Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, color = KadamTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(FormatUtils.formatBytes(file.sizeBytes), style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                        }
                        IconButton(onClick = { onRestoreFile(file) }) {
                            Icon(Icons.Filled.Restore, contentDescription = "Restore", tint = KadamStorageGreen)
                        }
                        IconButton(onClick = { onDeleteFileForever(file) }) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = "Delete forever", tint = KadamRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavouritesDetailView(
    favFolders: List<CloudFolder>,
    favFiles: List<CloudFile>,
    signedUrls: Map<String, String>,
    onFolderClick: (CloudFolder) -> Unit,
    onFolderMoreClick: (CloudFolder) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit
) {
    if (favFolders.isEmpty() && favFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Starred folders and files will appear here", color = KadamTextSecondary)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(favFolders, key = { "ff_${it.id}" }) { folder ->
                FolderListRow(
                    folder = folder,
                    subFolderCount = 0,
                    fileCount = 0,
                    onClick = { onFolderClick(folder) },
                    onMoreClick = { onFolderMoreClick(folder) }
                )
            }
            items(favFiles, key = { "ffl_${it.id}" }) { file ->
                FileListRow(
                    file = file,
                    signedUrl = signedUrls[file.id],
                    onClick = { onFileClick(file) },
                    onMoreClick = { onFileMoreClick(file) }
                )
            }
        }
    }
}

@Composable
private fun OfflineFilesDetailView(
    offlineFiles: List<CloudFile>,
    signedUrls: Map<String, String>,
    onFileClick: (CloudFile) -> Unit,
    onRemoveOffline: (CloudFile) -> Unit
) {
    if (offlineFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Files saved for offline viewing will appear here", color = KadamTextSecondary)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(offlineFiles, key = { it.id }) { file ->
                FileListRow(
                    file = file,
                    signedUrl = signedUrls[file.id],
                    onClick = { onFileClick(file) },
                    onMoreClick = { onRemoveOffline(file) }
                )
            }
        }
    }
}

@Composable
private fun SharedItemsDetailView(
    links: List<SharedLink>,
    onRevokeLink: (SharedLink) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    if (links.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Files you share via signed links will appear here", color = KadamTextSecondary)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(links, key = { it.id }) { link ->
                Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = KadamRed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(link.itemName, style = MaterialTheme.typography.titleSmall, color = KadamTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Expires ${FormatUtils.formatShortDate(link.expiresAt)}", style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                        }
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Kadam Cloud Link", link.signedUrl))
                            onShowMessage("Signed link copied")
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy link", tint = KadamTextPrimary)
                        }
                        IconButton(onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, link.itemName)
                                putExtra(Intent.EXTRA_TEXT, link.signedUrl)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share ${link.itemName}"))
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share", tint = KadamTextPrimary)
                        }
                        IconButton(onClick = { onRevokeLink(link) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Revoke link", tint = KadamTextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsDetailView(
    contacts: List<ContactItem>,
    onAddContact: (String, String) -> Unit,
    onDeleteContact: (ContactItem) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Add trusted contact", style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KadamRed,
                            unfocusedBorderColor = KadamDivider,
                            focusedTextColor = KadamTextPrimary,
                            unfocusedTextColor = KadamTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KadamRed,
                            unfocusedBorderColor = KadamDivider,
                            focusedTextColor = KadamTextPrimary,
                            unfocusedTextColor = KadamTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank() && email.isNotBlank()) {
                                onAddContact(name, email)
                                name = ""
                                email = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KadamWhiteAction, contentColor = KadamOnWhiteAction),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save contact", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        items(contacts, key = { it.id }) { contact ->
            Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarBadge(fullName = contact.contactName, size = 40.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(contact.contactName, style = MaterialTheme.typography.titleSmall, color = KadamTextPrimary)
                        Text(contact.contactEmail, style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                    }
                    IconButton(onClick = { onDeleteContact(contact) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove contact", tint = KadamTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsDetailView(uiState: KadamCloudUiState) {
    val items = listOf(
        Triple("First Cloud Upload", "Upload your first file to Kadam Cloud", uiState.activeFiles.isNotEmpty()),
        Triple("Drive Organizer", "Create at least 1 folder", uiState.activeFolders.isNotEmpty()),
        Triple("Media Collector", "Upload 5 photos or videos", uiState.activeFiles.count { it.category == "image" || it.category == "video" } >= 5),
        Triple("Private Sharer", "Generate a signed share link", uiState.sharedLinks.isNotEmpty()),
        Triple("Sync Guardian", "Configure a device folder sync", uiState.syncConfigs.isNotEmpty())
    )
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items) { (title, desc, unlocked) ->
            Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (unlocked) KadamFolderGold else KadamTextSecondary,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = KadamTextPrimary)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                    }
                    Text(
                        text = if (unlocked) "Unlocked" else "Locked",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) KadamStorageGreen else KadamTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceCentreDetailView(offlineBytes: Long, syncCount: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Devices, contentDescription = null, tint = KadamRed, modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("${Build.MANUFACTURER} ${Build.MODEL}", style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                    Text("Android ${Build.VERSION.RELEASE} · Active session", style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                    Text("Offline cache: ${FormatUtils.formatBytes(offlineBytes)} · $syncCount sync rules", style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailView(
    cameraUploadsEnabled: Boolean,
    isGridMode: Boolean,
    onToggleCameraUploads: (Boolean) -> Unit,
    onToggleGridMode: () -> Unit,
    onClearCache: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Camera uploads", style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                        Text("Automatically back up selected photos & videos", style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                    }
                    Switch(
                        checked = cameraUploadsEnabled,
                        onCheckedChange = onToggleCameraUploads,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = KadamRed)
                    )
                }
                HorizontalDivider(color = KadamDivider, modifier = Modifier.padding(vertical = 12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Default Drive grid view", style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                        Text("Show folders and files as 2-column cards", style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                    }
                    Switch(
                        checked = isGridMode,
                        onCheckedChange = { onToggleGridMode() },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = KadamRed)
                    )
                }
            }
        }

        Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Supabase Cloud Backend", style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (SupabaseConfig.isConfigured) "Connected to ${SupabaseConfig.url}" else "Pending configuration in AI Studio Secrets",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (SupabaseConfig.isConfigured) KadamStorageGreen else KadamRed
                )
            }
        }

        OutlinedButton(
            onClick = onClearCache,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Clear local preview cache", color = KadamTextPrimary)
        }
    }
}

@Composable
private fun ProfileDetailView(
    fullName: String,
    email: String,
    plan: String,
    onUpdateName: (String) -> Unit
) {
    var editedName by remember(fullName) { mutableStateOf(fullName) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatarBadge(fullName = fullName.ifBlank { email }, size = 56.dp)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(fullName.ifBlank { "Kadam User" }, style = MaterialTheme.typography.titleLarge, color = KadamTextPrimary)
                Text(email, style = MaterialTheme.typography.bodyMedium, color = KadamTextSecondary)
                Text("Plan: $plan", style = MaterialTheme.typography.bodySmall, color = KadamStorageGreen)
            }
        }
        OutlinedTextField(
            value = editedName,
            onValueChange = { editedName = it },
            label = { Text("Display name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = KadamRed,
                unfocusedBorderColor = KadamDivider,
                focusedTextColor = KadamTextPrimary,
                unfocusedTextColor = KadamTextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onUpdateName(editedName) },
            colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Save profile", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun UpgradePlanDetailView(breakdown: StorageBreakdown) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Kadam Cloud Free", style = MaterialTheme.typography.headlineMedium, color = KadamTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${FormatUtils.formatBytes(breakdown.quotaBytes)} private Supabase cloud storage included.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KadamTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Currently used: ${FormatUtils.formatBytes(breakdown.totalUsedBytes)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = KadamStorageGreen
                )
            }
        }
        Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Included Security & Features", style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("• Private Supabase Storage bucket with Row-Level Security", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text("• Expiring signed URLs for secure file sharing", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text("• Offline file caching & device folder sync", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun NotificationsDetailView(
    transfers: List<TransferTask>,
    sharedLinks: List<SharedLink>
) {
    if (transfers.isEmpty() && sharedLinks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No recent notifications", color = KadamTextSecondary)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(transfers.take(10), key = { "nt_${it.id}" }) { t ->
                Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (t.status == TransferStatus.FAILED) Icons.Filled.Error else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (t.status == TransferStatus.FAILED) KadamRed else KadamStorageGreen
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("${t.type.name.lowercase().replaceFirstChar { it.uppercase() }}: ${t.fileName}", color = KadamTextPrimary, style = MaterialTheme.typography.titleSmall)
                            Text(t.status.name, color = KadamTextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            items(sharedLinks.take(10), key = { "nl_${it.id}" }) { l ->
                Surface(color = KadamSurfaceCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = KadamRed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Shared link created for ${l.itemName}", color = KadamTextPrimary, style = MaterialTheme.typography.titleSmall)
                            Text("Expires ${FormatUtils.formatShortDate(l.expiresAt)}", color = KadamTextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
