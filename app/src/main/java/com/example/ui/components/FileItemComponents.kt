package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.ui.theme.FileBadgeArchive
import com.example.ui.theme.FileBadgeAudio
import com.example.ui.theme.FileBadgeDoc
import com.example.ui.theme.FileBadgeGeneric
import com.example.ui.theme.FileBadgePdf
import com.example.ui.theme.FileBadgeVideo
import com.example.ui.theme.KadamFolderGold
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamStorageGreen
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamSurfaceElevated
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.util.FormatUtils

@Composable
fun FolderListRow(
    folder: CloudFolder,
    subFolderCount: Int,
    fileCount: Int,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtitle = buildString {
        if (subFolderCount > 0) {
            append("$subFolderCount ${if (subFolderCount == 1) "folder" else "folders"}")
        }
        if (subFolderCount > 0 && fileCount >= 0) {
            if (fileCount > 0) append(" · ")
        }
        if (fileCount > 0 || subFolderCount == 0) {
            append("$fileCount ${if (fileCount == 1) "file" else "files"}")
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("folder_row_${folder.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Folder,
            contentDescription = "Folder",
            tint = KadamFolderGold,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = KadamTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (folder.isFavourite) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Favourite",
                        tint = KadamRed,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KadamTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("folder_more_${folder.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Folder options",
                tint = KadamTextSecondary
            )
        }
    }
}

@Composable
fun FileListRow(
    file: CloudFile,
    signedUrl: String?,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("file_row_${file.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumbnailOrIcon(
            file = file,
            signedUrl = signedUrl,
            size = 38.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = KadamTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (file.isFavourite) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Favourite",
                        tint = KadamRed,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (file.isOffline) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = "Available offline",
                        tint = KadamStorageGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (!label.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = KadamRed.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            color = KadamRed,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val dateText = FormatUtils.formatShortDate(file.updatedAt.ifBlank { file.createdAt })
            val metaText = if (dateText.isNotBlank()) {
                "${FormatUtils.formatBytes(file.sizeBytes)} · $dateText"
            } else {
                FormatUtils.formatBytes(file.sizeBytes)
            }
            Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall,
                color = KadamTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("file_more_${file.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "File options",
                tint = KadamTextSecondary
            )
        }
    }
}

@Composable
fun FolderGridCard(
    folder: CloudFolder,
    subFolderCount: Int,
    fileCount: Int,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Surface(
        color = KadamSurfaceCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = "Folder",
                    tint = KadamFolderGold,
                    modifier = Modifier.size(36.dp)
                )
                IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Options",
                        tint = KadamTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleSmall,
                color = KadamTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$subFolderCount folders · $fileCount files",
                style = MaterialTheme.typography.bodySmall,
                color = KadamTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FileGridCard(
    file: CloudFile,
    signedUrl: String?,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Surface(
        color = KadamSurfaceCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.3f)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                    .background(KadamSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if ((file.category == "image" || file.category == "video") && !signedUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = signedUrl,
                        contentDescription = file.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (file.category == "video") {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    FileThumbnailOrIcon(file = file, signedUrl = null, size = 44.dp)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = KadamTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = FormatUtils.formatBytes(file.sizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = KadamTextSecondary,
                        maxLines = 1
                    )
                }
                IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "File options",
                        tint = KadamTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FileThumbnailOrIcon(
    file: CloudFile,
    signedUrl: String?,
    size: Dp
) {
    if ((file.category == "image" || file.category == "video") && !signedUrl.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .background(KadamSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = signedUrl,
                contentDescription = file.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (file.category == "video") {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(16.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                )
            }
        }
    } else {
        val (icon, tint) = iconAndColorForFile(file)
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = file.category,
                tint = tint,
                modifier = Modifier.size(size * 0.6f)
            )
        }
    }
}

fun iconAndColorForFile(file: CloudFile): Pair<ImageVector, Color> {
    val ext = file.name.substringAfterLast('.', "").lowercase()
    return when {
        ext == "pdf" || file.mimeType.contains("pdf") -> Icons.Filled.PictureAsPdf to FileBadgePdf
        file.category == "image" -> Icons.Filled.Image to KadamRed
        file.category == "video" -> Icons.Filled.VideoFile to FileBadgeVideo
        file.category == "audio" -> Icons.Filled.AudioFile to FileBadgeAudio
        ext in setOf("zip", "rar", "7z", "tar", "gz") -> Icons.Filled.FolderZip to FileBadgeArchive
        file.category == "document" -> Icons.Filled.Description to FileBadgeDoc
        else -> Icons.Filled.InsertDriveFile to FileBadgeGeneric
    }
}

@Composable
fun UserAvatarBadge(
    fullName: String,
    size: Dp = 42.dp,
    avatarUrl: String? = null
) {
    val initials = fullName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "KC" }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFFE08B12)),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = Color(0xFF1A1205),
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.36f).sp
            )
        }
    }
}
