package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AlbumItem
import com.example.data.model.CloudFile
import com.example.data.model.MediaAlbum
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamLinkBlue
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
fun MediaCameraUploadTopIcon(
    cameraUploadsEnabled: Boolean,
    activeUploadsCount: Int
) {
    Box(
        modifier = Modifier.size(26.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Image,
            contentDescription = if (activeUploadsCount > 0) "Upload progress" else "Upload media",
            tint = KadamTextPrimary,
            modifier = Modifier.size(23.dp)
        )
        if (activeUploadsCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E88E5)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        } else if (!cameraUploadsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = KadamTextPrimary,
                    start = Offset(size.width * 0.16f, size.height * 0.18f),
                    end = Offset(size.width * 0.84f, size.height * 0.84f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun MediaSearchFullScreen(
    query: String,
    allMediaFiles: List<CloudFile>,
    albums: List<MediaAlbum>,
    albumItems: List<AlbumItem>,
    signedUrls: Map<String, String>,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onEnsureSignedUrl: (CloudFile) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onAlbumClick: (MediaAlbum) -> Unit
) {
    BackHandler(onBack = onBack)

    val trimmed = remember(query) { query.trim() }
    val matchedAlbums = remember(albums, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else albums.filter { it.name.contains(trimmed, ignoreCase = true) }
    }
    val matchedMedia = remember(allMediaFiles, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else allMediaFiles.filter { it.name.contains(trimmed, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top Bar: Back arrow + Outlined Search... bar matching screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("media_search_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = KadamTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "Search...",
                        color = KadamTextSecondary,
                        fontSize = 15.5.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = KadamTextSecondary
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = KadamTextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color(0xFF5A5A60),
                    focusedContainerColor = KadamBackground,
                    unfocusedContainerColor = KadamBackground,
                    focusedTextColor = KadamTextPrimary,
                    unfocusedTextColor = KadamTextPrimary,
                    cursorColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("media_search_input")
            )
        }

        if (trimmed.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MediaSearchEmptyMagnifierArt()
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "Find what you\u2019re looking for",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = KadamTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Search for photos, videos, and albums",
                        fontSize = 14.5.sp,
                        color = KadamTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (matchedAlbums.isEmpty() && matchedMedia.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MediaSearchEmptyMagnifierArt()
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "No results found",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = KadamTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Try searching with a different keyword for \"$trimmed\".",
                        fontSize = 14.sp,
                        color = KadamTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (matchedAlbums.isNotEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        Text(
                            text = "Albums",
                            style = MaterialTheme.typography.titleSmall,
                            color = KadamTextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(matchedAlbums, span = { GridItemSpan(3) }, key = { "salb_${it.id}" }) { album ->
                        val count = albumItems.count { it.albumId == album.id }
                        Surface(
                            color = KadamSurfaceCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clickable { onAlbumClick(album) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Collections,
                                    contentDescription = null,
                                    tint = KadamRed,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KadamTextPrimary
                                    )
                                    Text(
                                        text = "$count items",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KadamTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                if (matchedMedia.isNotEmpty()) {
                    item(span = { GridItemSpan(3) }) {
                        Text(
                            text = "Photos & Videos (${matchedMedia.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = KadamTextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(matchedMedia, key = { "smed_${it.id}" }) { file ->
                        LaunchedEffect(file.id) { onEnsureSignedUrl(file) }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(KadamSurfaceElevated)
                                .clickable { onFileClick(file) }
                        ) {
                            val url = signedUrls[file.id]
                            if (!url.isNullOrBlank()) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = file.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (file.category == "video") {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Play video",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(5.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatDuration(file.durationSeconds),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaSearchEmptyMagnifierArt() {
    Canvas(modifier = Modifier.size(96.dp)) {
        val w = size.width
        val h = size.height
        val ringStroke = 7.dp.toPx()
        val center = Offset(w * 0.43f, h * 0.43f)
        val radius = w * 0.28f

        drawCircle(
            color = KadamRed.copy(alpha = 0.14f),
            radius = w * 0.24f,
            center = Offset(w * 0.70f, h * 0.70f)
        )
        drawCircle(
            color = Color(0xFF5D5F64),
            radius = radius,
            center = center,
            style = Stroke(width = ringStroke)
        )
        drawLine(
            color = KadamRed,
            start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            end = Offset(w * 0.84f, h * 0.84f),
            strokeWidth = 8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MediaUploadProgressScreen(
    uploadTransfers: List<TransferTask>,
    onBack: () -> Unit,
    onOpenCameraUploadsSettings: () -> Unit,
    onPickMediaToUpload: () -> Unit,
    onCancelTransfer: (String) -> Unit,
    onRetryTransfer: (String) -> Unit,
    onClearCompleted: () -> Unit
) {
    BackHandler(onBack = onBack)

    val activeUploads = remember(uploadTransfers) {
        uploadTransfers.filter {
            it.status == TransferStatus.IN_PROGRESS || it.status == TransferStatus.QUEUED
        }
    }
    val finishedUploads = remember(uploadTransfers) {
        uploadTransfers.filter {
            it.status != TransferStatus.IN_PROGRESS && it.status != TransferStatus.QUEUED
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top App Bar matching Screenshot 5
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("media_progress_back")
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
                    text = "Progress",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KadamTextPrimary
                )
                Text(
                    text = if (activeUploads.isNotEmpty()) {
                        "Uploading: ${activeUploads.size} ${if (activeUploads.size == 1) "item" else "items"} left"
                    } else if (finishedUploads.isNotEmpty()) {
                        "${finishedUploads.size} recent ${if (finishedUploads.size == 1) "upload" else "uploads"}"
                    } else {
                        "No active uploads"
                    },
                    fontSize = 13.5.sp,
                    color = KadamTextSecondary
                )
            }
            IconButton(
                onClick = onOpenCameraUploadsSettings,
                modifier = Modifier.testTag("media_progress_settings")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Camera upload settings",
                    tint = KadamTextPrimary
                )
            }
        }

        if (uploadTransfers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = null,
                        tint = KadamTextSecondary,
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No uploads in progress",
                        style = MaterialTheme.typography.titleMedium,
                        color = KadamTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Photos and videos uploaded to Kadam Cloud will show live progress here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KadamTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onPickMediaToUpload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KadamWhiteAction,
                            contentColor = KadamOnWhiteAction
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Upload media", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (activeUploads.isNotEmpty()) {
                    item {
                        Text(
                            text = "In progress",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = KadamTextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(activeUploads, key = { it.id }) { task ->
                        MediaUploadProgressRow(
                            task = task,
                            onCancel = { onCancelTransfer(task.id) }
                        )
                    }
                }
                if (finishedUploads.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completed & history",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = KadamTextSecondary
                            )
                            Text(
                                text = "Clear done",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = KadamLinkBlue,
                                modifier = Modifier.clickable(onClick = onClearCompleted)
                            )
                        }
                    }
                    items(finishedUploads, key = { it.id }) { task ->
                        MediaUploadFinishedRow(
                            task = task,
                            onRetry = { onRetryTransfer(task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaUploadProgressRow(
    task: TransferTask,
    onCancel: () -> Unit
) {
    val pct = (task.progress * 100f).toInt().coerceIn(0, 100)
    val statusSuffix = when {
        task.status == TransferStatus.QUEUED || (task.transferredBytes == 0L && pct == 0) -> "0 B/s"
        pct >= 100 -> "Completing"
        else -> "Uploading"
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(KadamSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!task.sourceUri.isNullOrBlank()) {
                    AsyncImage(
                        model = task.sourceUri,
                        contentDescription = task.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        tint = KadamTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.fileName,
                    fontSize = 16.sp,
                    color = KadamTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = KadamTextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${FormatUtils.formatBytes(task.transferredBytes)} of ${FormatUtils.formatBytes(task.totalBytes)} \u00b7 $pct% \u00b7 $statusSuffix",
                        fontSize = 13.sp,
                        color = KadamTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cancel upload",
                    tint = KadamTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        LinearProgressIndicator(
            progress = { if (task.status == TransferStatus.QUEUED) 0f else task.progress },
            color = KadamStorageGreen,
            trackColor = Color(0xFF28282C),
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
        )
    }
}

@Composable
private fun MediaUploadFinishedRow(
    task: TransferTask,
    onRetry: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(KadamSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!task.sourceUri.isNullOrBlank()) {
                    AsyncImage(
                        model = task.sourceUri,
                        contentDescription = task.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        tint = KadamTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.fileName,
                    fontSize = 15.5.sp,
                    color = KadamTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val subtitle = when (task.status) {
                    TransferStatus.COMPLETED -> "Uploaded \u00b7 ${FormatUtils.formatBytes(task.totalBytes)}"
                    TransferStatus.FAILED -> task.errorMessage ?: "Upload failed"
                    TransferStatus.CANCELLED -> "Cancelled"
                    else -> ""
                }
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = if (task.status == TransferStatus.FAILED) KadamRed else KadamTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when (task.status) {
                TransferStatus.COMPLETED -> {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Uploaded",
                        tint = KadamStorageGreen,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(20.dp)
                    )
                }
                TransferStatus.FAILED, TransferStatus.CANCELLED -> {
                    IconButton(onClick = onRetry) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Retry upload",
                            tint = KadamWhiteAction
                        )
                    }
                }
                else -> Unit
            }
        }
        HorizontalDivider(color = KadamDivider)
    }
}
