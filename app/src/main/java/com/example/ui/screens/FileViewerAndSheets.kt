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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.MediaAlbum
import com.example.data.model.SharedLink
import com.example.ui.components.FileThumbnailOrIcon
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamFolderGold
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamSurface
import com.example.ui.theme.KadamSurfaceCard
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
    onDismiss: () -> Unit,
    onUploadFiles: () -> Unit,
    onUploadMedia: () -> Unit,
    onScanDoc: () -> Unit,
    onCreateFolder: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KadamSurface
    ) {
        Column(modifier = Modifier.padding(bottom = 28.dp)) {
            Text(
                text = "Add to Kadam Cloud",
                style = MaterialTheme.typography.titleLarge,
                color = KadamTextPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            SheetOptionRow(Icons.Filled.UploadFile, "Upload files", onClick = { onDismiss(); onUploadFiles() })
            SheetOptionRow(Icons.Filled.PhotoLibrary, "Upload photos & videos", onClick = { onDismiss(); onUploadMedia() })
            SheetOptionRow(Icons.Filled.DocumentScanner, "Scan document", onClick = { onDismiss(); onScanDoc() })
            SheetOptionRow(Icons.Filled.CreateNewFolder, "Create folder", onClick = { onDismiss(); onCreateFolder() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileActionSheet(
    file: CloudFile,
    hasAlbums: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onDownloadOffline: () -> Unit,
    onShare: () -> Unit,
    onToggleFavourite: () -> Unit,
    onAddToAlbum: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onTrash: () -> Unit,
    onInfo: () -> Unit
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
                FileThumbnailOrIcon(file = file, signedUrl = null, size = 38.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(file.name, style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(FormatUtils.formatBytes(file.sizeBytes), style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                }
            }
            HorizontalDivider(color = KadamDivider, modifier = Modifier.padding(vertical = 4.dp))
            SheetOptionRow(Icons.Filled.OpenInNew, "Open / Preview") { onDismiss(); onOpen() }
            SheetOptionRow(Icons.Filled.CloudDownload, if (file.isOffline) "Re-download offline" else "Save for offline") { onDismiss(); onDownloadOffline() }
            SheetOptionRow(Icons.Filled.Share, "Share signed link") { onDismiss(); onShare() }
            SheetOptionRow(
                if (file.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                if (file.isFavourite) "Remove from Favourites" else "Add to Favourites"
            ) { onDismiss(); onToggleFavourite() }
            if (hasAlbums && (file.category == "image" || file.category == "video" || file.category == "audio")) {
                SheetOptionRow(Icons.Filled.Collections, "Add to album / playlist") { onDismiss(); onAddToAlbum() }
            }
            SheetOptionRow(Icons.Filled.DriveFileRenameOutline, "Rename") { onDismiss(); onRename() }
            SheetOptionRow(Icons.AutoMirrored.Filled.DriveFileMove, "Move to folder") { onDismiss(); onMove() }
            SheetOptionRow(Icons.Filled.Info, "File info") { onDismiss(); onInfo() }
            SheetOptionRow(Icons.Filled.DeleteOutline, "Move to Rubbish bin", tint = KadamRed) { onDismiss(); onTrash() }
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
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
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
fun MoveToFolderModal(
    folders: List<CloudFolder>,
    onDismiss: () -> Unit,
    onSelectFolder: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("Move to folder", color = KadamTextPrimary) },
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
    onDismiss: () -> Unit,
    onSelectAlbum: (MediaAlbum) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KadamSurfaceCard,
        title = { Text("Add to album or playlist", color = KadamTextPrimary) },
        text = {
            LazyColumn(modifier = Modifier.height(220.dp)) {
                items(albums, key = { it.id }) { album ->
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
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = KadamTextSecondary) }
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
fun FileInfoModal(file: CloudFile, onDismiss: () -> Unit) {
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
                Text("Created: ${FormatUtils.formatShortDate(file.createdAt)}", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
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
    onOpenExternal: (File?, String?) -> Unit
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
            // Content viewer by category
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

            // Top overlay toolbar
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
            }
        }
    }
}
