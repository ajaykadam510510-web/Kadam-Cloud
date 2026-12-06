package com.example.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatSettings
import com.example.data.model.ChatThread
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.data.model.TransferType
import com.example.ui.components.FileListRow
import com.example.ui.components.FolderListRow
import com.example.ui.components.UserAvatarBadge
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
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
fun DeviceCentreScreen(
    offlineBytes: Long,
    syncCount: Int,
    cameraUploadsEnabled: Boolean,
    onBack: () -> Unit,
    onOpenSyncs: () -> Unit,
    onOpenCameraUploads: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showDeviceMenu by remember { mutableStateOf(false) }
    var showDeviceInfoDialog by remember { mutableStateOf(false) }

    val deviceName = remember {
        val mfg = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        if (model.startsWith(mfg, ignoreCase = true)) model else "$mfg $model"
    }
    val needsAttention = syncCount == 0 && !cameraUploadsEnabled
    val matchesSearch = searchQuery.isBlank() || deviceName.contains(searchQuery.trim(), ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("device_centre_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Device centre",
                style = MaterialTheme.typography.headlineMedium,
                color = KadamTextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                },
                modifier = Modifier.testTag("device_centre_search")
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search devices",
                    tint = KadamTextPrimary
                )
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search devices...", color = KadamTextSecondary) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = {
                        searchQuery = ""
                        showSearch = false
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = KadamTextSecondary)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KadamRed,
                    unfocusedBorderColor = KadamDivider,
                    focusedContainerColor = KadamSurfaceCard,
                    unfocusedContainerColor = KadamSurfaceCard,
                    focusedTextColor = KadamTextPrimary,
                    unfocusedTextColor = KadamTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Text(
                    text = "This device",
                    fontSize = 14.sp,
                    color = KadamTextSecondary,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp)
                )
            }

            if (matchesSearch) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (needsAttention) onOpenSyncs() else showDeviceInfoDialog = true
                            }
                            .padding(start = 24.dp, end = 8.dp, top = 12.dp, bottom = 14.dp)
                            .testTag("device_this_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DevicePhoneBadge()
                        Spacer(modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = deviceName,
                                fontSize = 17.sp,
                                color = KadamTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (needsAttention) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = KadamRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Attention needed",
                                        fontSize = 14.sp,
                                        color = KadamRed
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = KadamStorageGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Active · $syncCount sync rules",
                                        fontSize = 14.sp,
                                        color = KadamStorageGreen
                                    )
                                }
                            }
                        }
                        Box {
                            IconButton(onClick = { showDeviceMenu = true }) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Device options",
                                    tint = KadamTextSecondary
                                )
                            }
                            DropdownMenu(
                                expanded = showDeviceMenu,
                                onDismissRequest = { showDeviceMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Manage syncs") },
                                    onClick = {
                                        showDeviceMenu = false
                                        onOpenSyncs()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Camera uploads") },
                                    onClick = {
                                        showDeviceMenu = false
                                        onOpenCameraUploads()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Device details") },
                                    onClick = {
                                        showDeviceMenu = false
                                        showDeviceInfoDialog = true
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        color = KadamDivider,
                        modifier = Modifier.padding(start = 74.dp)
                    )
                }
            }

            item {
                Text(
                    text = "Other devices",
                    fontSize = 14.sp,
                    color = KadamTextSecondary,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 12.dp)
                )
                Text(
                    text = "No other devices connected",
                    fontSize = 14.sp,
                    color = KadamTextSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }
    }

    if (showDeviceInfoDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceInfoDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text(deviceName, color = KadamTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("OS: Android ${Build.VERSION.RELEASE}", color = KadamTextSecondary)
                    Text("Offline cache: ${FormatUtils.formatBytes(offlineBytes)}", color = KadamTextSecondary)
                    Text("Configured syncs: $syncCount", color = KadamTextSecondary)
                    Text(
                        "Camera uploads: ${if (cameraUploadsEnabled) "On" else "Off"}",
                        color = KadamTextSecondary
                    )
                    if (needsAttention) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Enable Camera uploads or add a folder sync to protect files on this device.",
                            color = KadamRed,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                if (needsAttention) {
                    Button(
                        onClick = {
                            showDeviceInfoDialog = false
                            onOpenSyncs()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White)
                    ) {
                        Text("Configure sync")
                    }
                } else {
                    TextButton(onClick = {
                        showDeviceInfoDialog = false
                        onShowMessage("Device status healthy")
                    }) {
                        Text("Done", color = KadamRed)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeviceInfoDialog = false }) {
                    Text("Close", color = KadamTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DevicePhoneBadge() {
    Box(
        modifier = Modifier
            .width(30.dp)
            .height(46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFFB5B7BC))
            .padding(vertical = 6.dp, horizontal = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF43454A)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Android,
                contentDescription = null,
                tint = Color(0xFF161618),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun TransfersScreen(
    transfers: List<TransferTask>,
    onBack: () -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit,
    onClearDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("transfers_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Transfers",
                style = MaterialTheme.typography.headlineMedium,
                color = KadamTextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (transfers.isNotEmpty()) {
                Text(
                    text = "Clear done",
                    color = KadamTextSecondary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clickable(onClick = onClearDone)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        if (transfers.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TransfersEmptyArrowsArt()
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "No transfers",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = KadamTextPrimary
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(transfers, key = { it.id }) { task ->
                    Surface(
                        color = KadamSurfaceCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
}

@Composable
private fun TransfersEmptyArrowsArt() {
    Canvas(modifier = Modifier.size(92.dp)) {
        val w = size.width
        val h = size.height
        val strokePx = 7.5.dp.toPx()

        // Glow behind red upward arrow
        drawCircle(
            color = KadamRed.copy(alpha = 0.2f),
            radius = w * 0.25f,
            center = Offset(w * 0.62f, h * 0.44f)
        )

        // Grey downward arrow (left)
        drawLine(
            color = Color(0xFF4F5157),
            start = Offset(w * 0.36f, h * 0.18f),
            end = Offset(w * 0.36f, h * 0.68f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        val downHead = Path().apply {
            moveTo(w * 0.19f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.69f)
            lineTo(w * 0.53f, h * 0.50f)
        }
        drawPath(
            path = downHead,
            color = Color(0xFF4F5157),
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Crimson upward arrow (right, overlapping)
        drawLine(
            color = KadamRed,
            start = Offset(w * 0.63f, h * 0.80f),
            end = Offset(w * 0.63f, h * 0.31f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        val upHead = Path().apply {
            moveTo(w * 0.46f, h * 0.49f)
            lineTo(w * 0.63f, h * 0.30f)
            lineTo(w * 0.80f, h * 0.49f)
        }
        drawPath(
            path = upHead,
            color = KadamRed,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun FavouritesScreen(
    favFolders: List<CloudFolder>,
    favFiles: List<CloudFile>,
    signedUrls: Map<String, String>,
    onBack: () -> Unit,
    onFolderClick: (CloudFolder) -> Unit,
    onFolderMoreClick: (CloudFolder) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("favourites_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Favourites",
                style = MaterialTheme.typography.headlineMedium,
                color = KadamTextPrimary
            )
        }

        if (favFolders.isEmpty() && favFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FavouritesEmptyHeartsArt()
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "No favourites found",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = KadamTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Add files and folders to Favourites to see them here",
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = KadamTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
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
}

@Composable
private fun FavouritesEmptyHeartsArt() {
    Canvas(modifier = Modifier.size(96.dp)) {
        val w = size.width
        val h = size.height

        fun heartPath(cx: Float, cy: Float, scale: Float): Path {
            return Path().apply {
                moveTo(cx, cy + 28f * scale)
                cubicTo(
                    cx - 42f * scale, cy + 2f * scale,
                    cx - 38f * scale, cy - 30f * scale,
                    cx - 16f * scale, cy - 30f * scale
                )
                cubicTo(
                    cx - 4f * scale, cy - 30f * scale,
                    cx, cy - 18f * scale,
                    cx, cy - 14f * scale
                )
                cubicTo(
                    cx, cy - 18f * scale,
                    cx + 4f * scale, cy - 30f * scale,
                    cx + 16f * scale, cy - 30f * scale
                )
                cubicTo(
                    cx + 38f * scale, cy - 30f * scale,
                    cx + 42f * scale, cy + 2f * scale,
                    cx, cy + 28f * scale
                )
                close()
            }
        }

        val unit = w / 100f
        // Subtle glow behind crimson heart
        drawCircle(
            color = KadamRed.copy(alpha = 0.2f),
            radius = w * 0.26f,
            center = Offset(w * 0.56f, h * 0.48f)
        )
        // Front/Back Crimson heart (right)
        drawPath(
            path = heartPath(w * 0.57f, h * 0.46f, unit * 0.86f),
            color = KadamRed
        )
        // Translucent dark grey heart (left, overlapping)
        drawPath(
            path = heartPath(w * 0.41f, h * 0.54f, unit * 0.86f),
            color = Color(0xFF4F5157).copy(alpha = 0.82f)
        )
    }
}

@Composable
fun ChatsScreen(
    chatSettings: ChatSettings,
    threads: List<ChatThread>,
    contacts: List<ContactItem>,
    onBack: () -> Unit,
    onSetStatus: (String) -> Unit,
    onOpenChatSettings: () -> Unit,
    onSendMessage: (threadId: String, title: String, contactEmail: String?, text: String) -> Unit,
    onStartContactChat: (ContactItem) -> Unit,
    onClearThread: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Chats, 1: Meetings
    var showStatusMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var openThreadId by remember { mutableStateOf<String?>(null) }
    var rowMenuThread by remember { mutableStateOf<ChatThread?>(null) }
    var showNewChatDialog by remember { mutableStateOf(false) }

    val activeThread = remember(threads, openThreadId) {
        threads.firstOrNull { it.id == openThreadId }
    }

    if (activeThread != null) {
        BackHandler { openThreadId = null }
        ChatConversationView(
            thread = activeThread,
            onBack = { openThreadId = null },
            onSend = { text ->
                onSendMessage(activeThread.id, activeThread.title, activeThread.contactEmail, text)
            },
            onClear = { onClearThread(activeThread.id) }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar with Chats + Status selector + Overflow Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chats_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = KadamTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chats",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KadamTextPrimary
                    )
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { showStatusMenu = true }
                                .padding(vertical = 2.dp)
                                .testTag("chats_status_selector")
                        ) {
                            Text(
                                text = chatSettings.status,
                                fontSize = 14.sp,
                                color = KadamTextSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Change status",
                                tint = KadamTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showStatusMenu,
                            onDismissRequest = { showStatusMenu = false }
                        ) {
                            listOf("Online", "Away", "Busy", "Offline").forEach { statusOption ->
                                DropdownMenuItem(
                                    text = { Text(statusOption) },
                                    onClick = {
                                        showStatusMenu = false
                                        onSetStatus(statusOption)
                                    }
                                )
                            }
                        }
                    }
                }
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("chats_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Chat options",
                            tint = KadamTextPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Chat settings") },
                            onClick = {
                                showOverflowMenu = false
                                onOpenChatSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("New chat") },
                            onClick = {
                                showOverflowMenu = false
                                showNewChatDialog = true
                            }
                        )
                    }
                }
            }

            // Tabs: Chats | Meetings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                listOf("Chats", "Meetings").forEachIndexed { idx, label ->
                    val isSelected = selectedTab == idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx }
                            .padding(top = 8.dp)
                            .testTag("chats_tab_${label.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) KadamTextPrimary else KadamTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(if (isSelected) KadamRed else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = KadamDivider)

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(threads, key = { it.id }) { thread ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openThreadId = thread.id }
                                .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                                .testTag("chat_thread_${thread.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (thread.isNoteToSelf) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0097A7)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = "Note to self",
                                        tint = Color(0xFF0A2E36),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else {
                                UserAvatarBadge(fullName = thread.title, size = 42.dp)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = thread.title,
                                    fontSize = 16.sp,
                                    color = KadamTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = thread.subtitle,
                                    fontSize = 14.sp,
                                    color = KadamTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = thread.updatedAtLabel,
                                    fontSize = 12.5.sp,
                                    color = KadamTextSecondary,
                                    maxLines = 1
                                )
                            }
                            Box {
                                IconButton(onClick = { rowMenuThread = thread }) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "Thread options",
                                        tint = KadamTextSecondary
                                    )
                                }
                                DropdownMenu(
                                    expanded = rowMenuThread?.id == thread.id,
                                    onDismissRequest = { rowMenuThread = null }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Open") },
                                        onClick = {
                                            rowMenuThread = null
                                            openThreadId = thread.id
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear history") },
                                        onClick = {
                                            rowMenuThread = null
                                            onClearThread(thread.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = KadamRed,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No scheduled meetings",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Start an encrypted Kadam Cloud meeting and share the invite link with your contacts.",
                            fontSize = 14.sp,
                            color = KadamTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        OutlinedButton(
                            onClick = {
                                val roomCode = java.util.UUID.randomUUID().toString().take(8)
                                val inviteIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Kadam Cloud Meeting")
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join my Kadam Cloud meeting room: kadamcloud://meet/$roomCode"
                                    )
                                }
                                context.startActivity(Intent.createChooser(inviteIntent, "Share meeting invite"))
                                onShowMessage("Meeting invite created")
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Share meeting invite", color = KadamTextPrimary)
                        }
                    }
                }
            }
        }

        // Bottom-right white rounded-square FAB matching screenshot
        FloatingActionButton(
            onClick = { showNewChatDialog = true },
            containerColor = KadamWhiteAction,
            contentColor = KadamOnWhiteAction,
            shape = RoundedCornerShape(16.dp),
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .size(56.dp)
                .testTag("chats_new_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "New chat",
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Start conversation", color = KadamTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = KadamSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showNewChatDialog = false
                                openThreadId = "note_to_self"
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, tint = Color(0xFF0097A7))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Note to self", color = KadamTextPrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                    if (contacts.isEmpty()) {
                        Text(
                            text = "Add contacts in Menu → Contacts to start chatting with others.",
                            color = KadamTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        contacts.forEach { c ->
                            Surface(
                                color = KadamSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNewChatDialog = false
                                        onStartContactChat(c)
                                        openThreadId = "contact_${c.id}"
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatarBadge(fullName = c.contactName, size = 32.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(c.contactName, color = KadamTextPrimary, fontWeight = FontWeight.Medium)
                                        Text(c.contactEmail, color = KadamTextSecondary, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewChatDialog = false }) {
                    Text("Close", color = KadamRed)
                }
            }
        )
    }
}

@Composable
private fun ChatConversationView(
    thread: ChatThread,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onClear: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KadamTextPrimary)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(thread.title, style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                if (!thread.contactEmail.isNullOrBlank()) {
                    Text(thread.contactEmail, style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                }
            }
            if (thread.messages.isNotEmpty()) {
                TextButton(onClick = onClear) {
                    Text("Clear", color = KadamRed)
                }
            }
        }
        HorizontalDivider(color = KadamDivider)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (thread.messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (thread.isNoteToSelf) "Write a private note to yourself below" else "No messages yet",
                            color = KadamTextSecondary
                        )
                    }
                }
            } else {
                items(thread.messages, key = { it.id }) { msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.isFromMe) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            color = if (msg.isFromMe) Color(0xFF2B2B2F) else KadamSurfaceCard,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(msg.text, color = KadamTextPrimary, fontSize = 15.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(msg.timestampLabel, color = KadamTextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = KadamDivider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Type a message...", color = KadamTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KadamRed,
                    unfocusedBorderColor = KadamDivider,
                    focusedContainerColor = KadamSurfaceCard,
                    unfocusedContainerColor = KadamSurfaceCard,
                    focusedTextColor = KadamTextPrimary,
                    unfocusedTextColor = KadamTextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (draft.isNotBlank()) KadamRed else KadamTextSecondary
                )
            }
        }
    }
}
