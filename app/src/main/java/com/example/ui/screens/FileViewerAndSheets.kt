package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Quickreply
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.ChatThread
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.MediaAlbum
import com.example.data.model.SharedLink
import com.example.ui.components.FileThumbnailOrIcon
import com.example.ui.components.UserAvatarBadge
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamFolderGold
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamStorageGreen
import com.example.ui.theme.KadamSurface
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamSurfaceElevated
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWhiteAction
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAndUploadSheet(
    showCreateFolderOption: Boolean = false,
    onDismiss: () -> Unit,
    onUploadFiles: () -> Unit,
    onUploadFolder: () -> Unit,
    onCreateFolder: () -> Unit,
    onScanDoc: () -> Unit,
    onCapture: () -> Unit,
    onNewTextFile: () -> Unit,
    onOpenLink: () -> Unit,
    onAddNewSync: () -> Unit,
    onAddNewBackup: () -> Unit,
    onNewChat: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KadamSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 24.dp)
        ) {
            SheetSectionTitle("Upload")
            SheetOptionRow(Icons.Outlined.UploadFile, "Upload files") {
                onDismiss()
                onUploadFiles()
            }
            SheetOptionRow(Icons.Outlined.DriveFolderUpload, "Upload folder") {
                onDismiss()
                onUploadFolder()
            }
            if (showCreateFolderOption) {
                SheetOptionRow(Icons.Outlined.CreateNewFolder, "New folder") {
                    onDismiss()
                    onCreateFolder()
                }
            }
            SheetOptionRow(Icons.Outlined.DocumentScanner, "Scan document") {
                onDismiss()
                onScanDoc()
            }
            SheetOptionRow(Icons.Outlined.PhotoCamera, "Capture") {
                onDismiss()
                onCapture()
            }
            SheetOptionRow(Icons.Outlined.NoteAdd, "New text file") {
                onDismiss()
                onNewTextFile()
            }
            SheetOptionRow(Icons.Outlined.Link, "Open link") {
                onDismiss()
                onOpenLink()
            }

            Spacer(modifier = Modifier.height(8.dp))
            SheetSectionTitle("Sync")
            SheetOptionRow(Icons.Rounded.Sync, "Add new sync") {
                onDismiss()
                onAddNewSync()
            }
            SheetOptionRow(Icons.Outlined.Storage, "Add new backup") {
                onDismiss()
                onAddNewBackup()
            }

            Spacer(modifier = Modifier.height(8.dp))
            SheetSectionTitle("Chat")
            SheetOptionRow(Icons.Outlined.ChatBubbleOutline, "New chat") {
                onDismiss()
                onNewChat()
            }
        }
    }
}

@Composable
private fun SheetSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = KadamTextSecondary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileActionSheet(
    file: CloudFile,
    signedUrl: String? = null,
    label: String? = null,
    onDismiss: () -> Unit,
    onInfo: () -> Unit,
    onToggleFavourite: () -> Unit,
    onLabel: () -> Unit,
    onAddToAlbumOrPlaylist: () -> Unit,
    onOpenWith: () -> Unit,
    onDownload: () -> Unit,
    onCopyToOffline: () -> Unit,
    onShareLink: () -> Unit,
    onShare: () -> Unit,
    onSendToChat: () -> Unit,
    onRename: () -> Unit,
    onHideProOnly: () -> Unit,
    onMove: () -> Unit,
    onCopy: () -> Unit,
    onTrash: () -> Unit
) {
    val isPlaylistMedia = file.category == "video" || file.category == "audio"
    val collectionActionLabel = when {
        isPlaylistMedia -> "Add to playlist"
        file.category == "image" -> "Add to album"
        else -> "Add to album / playlist"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KadamSurface
    ) {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            // Fixed Sheet Header matching screenshots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FileThumbnailOrIcon(file = file, signedUrl = signedUrl, size = 42.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = KadamTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val dt = FormatUtils.formatDateTime(file.updatedAt.ifBlank { file.createdAt })
                    val meta = if (dt.isNotBlank()) {
                        "${FormatUtils.formatBytes(file.sizeBytes)} · $dt"
                    } else {
                        FormatUtils.formatBytes(file.sizeBytes)
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadamTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = KadamDivider, modifier = Modifier.padding(vertical = 4.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SheetOptionRow(Icons.Outlined.Info, "Info") { onDismiss(); onInfo() }
                SheetOptionRow(
                    icon = if (file.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (file.isFavourite) "Remove from Favourites" else "Favourite",
                    tint = if (file.isFavourite) KadamRed else KadamTextPrimary
                ) { onDismiss(); onToggleFavourite() }
                SheetOptionRow(
                    icon = Icons.AutoMirrored.Outlined.Label,
                    label = "Label",
                    trailingText = label?.takeIf { it.isNotBlank() }
                ) { onDismiss(); onLabel() }
                if (file.category == "image" || file.category == "video" || file.category == "audio") {
                    SheetOptionRow(Icons.Filled.PlaylistAdd, collectionActionLabel) {
                        onDismiss()
                        onAddToAlbumOrPlaylist()
                    }
                }
                HorizontalDivider(
                    color = KadamDivider.copy(alpha = 0.65f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
                SheetOptionRow(Icons.AutoMirrored.Outlined.OpenInNew, "Open with") {
                    onDismiss()
                    onOpenWith()
                }
                SheetOptionRow(Icons.Outlined.FileDownload, "Download") {
                    onDismiss()
                    onDownload()
                }
                SheetOptionRow(
                    icon = if (file.isOffline) Icons.Filled.CloudDone else Icons.Outlined.CloudDownload,
                    label = if (file.isOffline) "Remove offline copy" else "Copy to offline",
                    tint = if (file.isOffline) KadamStorageGreen else KadamTextPrimary
                ) {
                    onDismiss()
                    onCopyToOffline()
                }
                HorizontalDivider(
                    color = KadamDivider.copy(alpha = 0.65f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
                SheetOptionRow(Icons.Outlined.Link, "Share link") {
                    onDismiss()
                    onShareLink()
                }
                SheetOptionRow(Icons.Outlined.Share, "Share") {
                    onDismiss()
                    onShare()
                }
                SheetOptionRow(Icons.Outlined.Quickreply, "Send to chat") {
                    onDismiss()
                    onSendToChat()
                }
                HorizontalDivider(
                    color = KadamDivider.copy(alpha = 0.65f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
                SheetOptionRow(Icons.Outlined.Edit, "Rename") {
                    onDismiss()
                    onRename()
                }
                SheetOptionRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = "Hide",
                    trailingText = "Pro only"
                ) {
                    onDismiss()
                    onHideProOnly()
                }
                SheetOptionRow(Icons.Filled.OpenWith, "Move") {
                    onDismiss()
                    onMove()
                }
                SheetOptionRow(Icons.Outlined.ContentCopy, "Copy") {
                    onDismiss()
                    onCopy()
                }
                HorizontalDivider(
                    color = KadamDivider.copy(alpha = 0.65f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
                SheetOptionRow(
                    icon = Icons.Outlined.Delete,
                    label = "Move to Rubbish bin",
                    tint = KadamRed
                ) {
                    onDismiss()
                    onTrash()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderActionSheet(
    folder: CloudFolder,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavourite: () -> Unit,
    onRename: () -> Unit,
    onTrash: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KadamSurface
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Folder, contentDescription = null, tint = KadamFolderGold, modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(folder.name, style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
            }
            HorizontalDivider(color = KadamDivider, modifier = Modifier.padding(vertical = 4.dp))
            SheetOptionRow(Icons.Filled.OpenInNew, "Open folder") { onDismiss(); onOpen() }
            SheetOptionRow(
                if (folder.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                if (folder.isFavourite) "Remove from Favourites" else "Add to Favourites"
            ) { onDismiss(); onToggleFavourite() }
            SheetOptionRow(Icons.Filled.DriveFileRenameOutline, "Rename") { onDismiss(); onRename() }
            SheetOptionRow(Icons.Filled.DeleteOutline, "Move to Rubbish bin", tint = KadamRed) { onDismiss(); onTrash() }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    label: String,
    tint: Color = KadamTextPrimary,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("sheet_option_${label.lowercase().replace(' ', '_')}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = KadamTextSecondary
            )
        }
    }
}

@Composable
fun TextInputModal(
    title: String,
    initialValue: String = "",
    placeholder: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text(title, color = KadamTextPrimary) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder, color = KadamTextSecondary) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KadamRed,
                    unfocusedBorderColor = KadamDivider,
                    focusedTextColor = KadamTextPrimary,
                    unfocusedTextColor = KadamTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
        }
    )
}

@Composable
fun NewTextFileModal(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var fileName by remember { mutableStateOf("note.txt") }
    var content by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("New text file", color = KadamTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File name", color = KadamTextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KadamRed,
                        unfocusedBorderColor = KadamDivider,
                        focusedTextColor = KadamTextPrimary,
                        unfocusedTextColor = KadamTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("Write your note here...", color = KadamTextSecondary) },
                    minLines = 4,
                    maxLines = 8,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KadamRed,
                        unfocusedBorderColor = KadamDivider,
                        focusedTextColor = KadamTextPrimary,
                        unfocusedTextColor = KadamTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(fileName.trim(), content) },
                enabled = fileName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) { Text("Save & Upload") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
        }
    )
}

@Composable
fun OpenLinkModal(
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var urlInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("Open link", color = KadamTextPrimary) },
        text = {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = { Text("Paste Kadam Cloud or web link (https://...)", color = KadamTextSecondary) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KadamRed,
                    unfocusedBorderColor = KadamDivider,
                    focusedTextColor = KadamTextPrimary,
                    unfocusedTextColor = KadamTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = urlInput.trim()
                    if (trimmed.isNotBlank()) onOpenUrl(trimmed)
                },
                enabled = urlInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) { Text("Open") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
        }
    )
}

@Composable
fun NewChatModal(
    contacts: List<ContactItem>,
    onDismiss: () -> Unit,
    onStartChat: (String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("New chat", color = KadamTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Name", color = KadamTextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KadamRed,
                        unfocusedBorderColor = KadamDivider,
                        focusedTextColor = KadamTextPrimary,
                        unfocusedTextColor = KadamTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = { Text("Email address (optional)", color = KadamTextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KadamRed,
                        unfocusedBorderColor = KadamDivider,
                        focusedTextColor = KadamTextPrimary,
                        unfocusedTextColor = KadamTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (contacts.isNotEmpty()) {
                    Text("Contacts", style = MaterialTheme.typography.labelMedium, color = KadamTextSecondary)
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(contacts, key = { it.id }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onStartChat(contact.contactName, contact.contactEmail) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatarBadge(fullName = contact.contactName, size = 32.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(contact.contactName, color = KadamTextPrimary, style = MaterialTheme.typography.bodyMedium)
                                    Text(contact.contactEmail, color = KadamTextSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStartChat(name, email) },
                enabled = name.isNotBlank() || email.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) { Text("Start chat") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
        }
    )
}

@Composable
fun MoveToFolderModal(
    title: String = "Move to folder",
    folders: List<CloudFolder>,
    onDismiss: () -> Unit,
    onSelectFolder: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text(title, color = KadamTextPrimary) },
        text = {
            LazyColumn(modifier = Modifier.height(260.dp)) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFolder(null) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = KadamFolderGold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Cloud drive (Root)", color = KadamTextPrimary)
                    }
                }
                items(folders, key = { it.id }) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectFolder(folder.id) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = KadamFolderGold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(folder.name, color = KadamTextPrimary)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
        }
    )
}

@Composable
fun AddToAlbumModal(
    albums: List<MediaAlbum>,
    preferredKind: String = "album",
    onDismiss: () -> Unit,
    onSelectAlbum: (MediaAlbum) -> Unit,
    onCreateNew: (String, String) -> Unit = { _, _ -> }
) {
    var newName by remember { mutableStateOf("") }
    val filtered = remember(albums, preferredKind) {
        val matching = albums.filter { it.kind == preferredKind }
        if (matching.isNotEmpty()) matching else albums
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = {
            Text(
                if (preferredKind == "playlist") "Add to playlist" else "Add to album or playlist",
                color = KadamTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (filtered.isEmpty()) {
                    Text(
                        text = if (preferredKind == "playlist") "Create your first playlist below." else "Create your first album below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KadamTextSecondary
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                        items(filtered, key = { it.id }) { album ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectAlbum(album) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Collections, contentDescription = null, tint = KadamRed)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("${album.name} (${album.kind})", color = KadamTextPrimary)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = {
                        Text(
                            if (preferredKind == "playlist") "New playlist name" else "New album name",
                            color = KadamTextSecondary
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KadamRed,
                        unfocusedBorderColor = KadamDivider,
                        focusedTextColor = KadamTextPrimary,
                        unfocusedTextColor = KadamTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (newName.isNotBlank()) {
                Button(
                    onClick = { onCreateNew(newName.trim(), preferredKind) },
                    colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
                ) {
                    Text("Create")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelPickerModal(
    initialLabel: String?,
    onDismiss: () -> Unit,
    onApplyLabel: (String?) -> Unit
) {
    var customLabel by remember(initialLabel) { mutableStateOf(initialLabel.orEmpty()) }
    val presets = listOf("Important", "Work", "Personal", "Receipts", "Camera")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("Label", color = KadamTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = customLabel.equals(preset, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { customLabel = preset },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KadamRed,
                                selectedLabelColor = Color.White,
                                containerColor = KadamSurfaceElevated,
                                labelColor = KadamTextPrimary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    placeholder = { Text("Custom label", color = KadamTextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KadamRed,
                        unfocusedBorderColor = KadamDivider,
                        focusedTextColor = KadamTextPrimary,
                        unfocusedTextColor = KadamTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplyLabel(customLabel.trim().ifBlank { null }) },
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (!initialLabel.isNullOrBlank()) {
                    TextButton(onClick = { onApplyLabel(null) }) {
                        Text("Clear", color = KadamRed)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = KadamTextSecondary)
                }
            }
        }
    )
}

@Composable
fun SendToChatModal(
    itemCount: Int,
    threads: List<ChatThread>,
    onDismiss: () -> Unit,
    onSelectThread: (ChatThread, String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = {
            Text(
                text = if (itemCount == 1) "Send to chat" else "Send $itemCount items to chat",
                color = KadamTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Add a message (optional)", color = KadamTextSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KadamRed,
                        unfocusedBorderColor = KadamDivider,
                        focusedTextColor = KadamTextPrimary,
                        unfocusedTextColor = KadamTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    items(threads, key = { it.id }) { thread ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectThread(thread, note) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (thread.isNoteToSelf) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0097A7)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = Color(0xFF0A2E36),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                UserAvatarBadge(fullName = thread.title, size = 34.dp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(thread.title, color = KadamTextPrimary, style = MaterialTheme.typography.bodyLarge)
                                if (!thread.contactEmail.isNullOrBlank()) {
                                    Text(thread.contactEmail, color = KadamTextSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
        }
    )
}

@Composable
fun ProOnlyFeatureModal(
    featureName: String,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("$featureName is Pro only", color = KadamTextPrimary) },
        text = {
            Text(
                text = "Upgrade to Kadam Cloud Pro to hide sensitive photos, videos, and files inside a locked private vault.",
                style = MaterialTheme.typography.bodyMedium,
                color = KadamTextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onUpgrade,
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) {
                Text("Upgrade")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now", color = KadamTextSecondary)
            }
        }
    )
}

@Composable
fun ShareLinkResultModal(
    link: SharedLink,
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("Private signed link ready", color = KadamTextPrimary) },
        text = {
            Column {
                Text(
                    text = "Anyone with this temporary signed URL can access \"${link.itemName}\" until ${FormatUtils.formatShortDate(link.expiresAt)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KadamTextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(color = KadamBackground, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = link.signedUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = KadamTextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, link.itemName)
                        putExtra(Intent.EXTRA_TEXT, link.signedUrl)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share ${link.itemName}"))
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
            ) { Text("Share") }
        },
        dismissButton = {
            TextButton(onClick = {
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("Kadam Cloud Link", link.signedUrl))
                onCopied()
                onDismiss()
            }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy", color = KadamTextPrimary)
            }
        }
    )
}

@Composable
fun FileInfoModal(
    file: CloudFile,
    folderName: String? = null,
    label: String? = null,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("File Details", color = KadamTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Name: ${file.name}", color = KadamTextPrimary, style = MaterialTheme.typography.bodyMedium)
                Text("Size: ${FormatUtils.formatBytes(file.sizeBytes)}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text("Type: ${file.mimeType}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text("Category: ${file.category}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                if (file.durationSeconds != null && file.durationSeconds > 0) {
                    Text("Duration: ${FormatUtils.formatDuration(file.durationSeconds)}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                Text("Location: ${folderName ?: "Cloud drive"}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                if (!label.isNullOrBlank()) {
                    Text("Label: $label", color = KadamRed, style = MaterialTheme.typography.bodyMedium)
                }
                Text("Created: ${FormatUtils.formatDateTime(file.createdAt).ifBlank { FormatUtils.formatShortDate(file.createdAt) }}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text("Offline pinned: ${if (file.isOffline) "Yes" else "No"}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = KadamRed) }
        }
    )
}

@Composable
fun FullScreenFileViewerDialog(
    file: CloudFile,
    signedUrl: String?,
    localFile: File?,
    onDismiss: () -> Unit,
    onToggleFavourite: () -> Unit,
    onDownloadOffline: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: (File?, String?) -> Unit,
    onDelete: () -> Unit = {}
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            when {
                file.category == "image" -> {
                    var scale by remember { mutableFloatStateOf(1f) }
                    val model: Any? = localFile ?: signedUrl
                    if (model == null) {
                        CircularProgressIndicator(color = KadamRed, modifier = Modifier.align(Alignment.Center))
                    } else {
                        AsyncImage(
                            model = model,
                            contentDescription = file.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(1f, 4f)
                                    }
                                }
                                .graphicsLayer(scaleX = scale, scaleY = scale)
                        )
                    }
                }
                file.category == "video" || file.category == "audio" -> {
                    val uriToPlay: Uri? = when {
                        localFile != null && localFile.exists() -> Uri.fromFile(localFile)
                        !signedUrl.isNullOrBlank() -> Uri.parse(signedUrl)
                        else -> null
                    }
                    if (uriToPlay == null) {
                        CircularProgressIndicator(color = KadamRed, modifier = Modifier.align(Alignment.Center))
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(uriToPlay)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center)
                        )
                    }
                }
                file.mimeType.startsWith("text/") || file.name.endsWith(".txt", true) || file.name.endsWith(".md", true) || file.name.endsWith(".csv", true) -> {
                    var textContent by remember(file.id, signedUrl, localFile) { mutableStateOf<String?>(null) }
                    LaunchedEffect(file.id, signedUrl, localFile) {
                        textContent = withContext(Dispatchers.IO) {
                            try {
                                when {
                                    localFile != null && localFile.exists() -> localFile.readText().take(20000)
                                    !signedUrl.isNullOrBlank() -> URL(signedUrl).readText().take(20000)
                                    else -> null
                                }
                            } catch (e: Exception) {
                                "Unable to load text preview: ${e.message}"
                            }
                        }
                    }
                    if (textContent == null) {
                        CircularProgressIndicator(color = KadamRed, modifier = Modifier.align(Alignment.Center))
                    } else {
                        Text(
                            text = textContent ?: "",
                            color = KadamTextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 72.dp, bottom = 72.dp, start = 16.dp, end = 16.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FileThumbnailOrIcon(file = file, signedUrl = null, size = 72.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(file.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${FormatUtils.formatBytes(file.sizeBytes)} · ${file.mimeType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KadamTextSecondary
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { onOpenExternal(localFile, signedUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = KadamWhiteAction, contentColor = KadamOnWhiteAction),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open file", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
                }
                Text(
                    text = file.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleFavourite) {
                    Icon(
                        imageVector = if (file.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (file.isFavourite) KadamRed else Color.White
                    )
                }
                IconButton(onClick = onDownloadOffline) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = "Save offline", tint = Color.White)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "Share link", tint = Color.White)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("viewer_delete_button")
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Move to Rubbish bin", tint = Color.White)
                }
            }
        }
    }
}
