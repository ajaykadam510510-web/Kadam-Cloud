package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CloudFile
import com.example.data.model.MediaAlbum
import com.example.data.model.MediaTimelineGrouping
import com.example.ui.KadamCloudUiState
import com.example.ui.components.FileListRow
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
fun MediaScreen(
    uiState: KadamCloudUiState,
    cameraUploadsEnabled: Boolean,
    hideCameraBanner: Boolean,
    gallerySubfolders: Boolean = true,
    onEnableCameraUploads: () -> Unit,
    onDismissCameraBanner: () -> Unit,
    onPickMediaToUpload: () -> Unit,
    onGroupingChange: (MediaTimelineGrouping) -> Unit,
    onEnsureSignedUrl: (CloudFile) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit,
    onCreateAlbum: (String, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showTopMenu by remember { mutableStateOf(false) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var createKind by remember { mutableStateOf("album") }
    var selectedAlbum by remember { mutableStateOf<MediaAlbum?>(null) }

    val mediaFiles = remember(uiState.activeFiles, searchQuery, gallerySubfolders) {
        val base = uiState.activeFiles.filter {
            (it.category == "image" || it.category == "video") && (gallerySubfolders || it.folderId == null)
        }
        if (searchQuery.isBlank()) base else base.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val videoFiles = remember(mediaFiles) { mediaFiles.filter { it.category == "video" } }
    val audioAndVideo = remember(uiState.activeFiles) {
        uiState.activeFiles.filter { it.category == "audio" || it.category == "video" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 16.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.nav_media),
                    style = MaterialTheme.typography.headlineLarge,
                    color = KadamTextPrimary
                )
                Row {
                    IconButton(
                        onClick = onPickMediaToUpload,
                        modifier = Modifier.testTag("media_upload_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = "Upload media",
                            tint = if (cameraUploadsEnabled) KadamStorageGreen else KadamTextPrimary
                        )
                    }
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search media",
                            tint = KadamTextPrimary
                        )
                    }
                    Box {
                        IconButton(onClick = { showTopMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Media options",
                                tint = KadamTextPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = { showTopMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Upload photos & videos") },
                                onClick = {
                                    showTopMenu = false
                                    onPickMediaToUpload()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Create album") },
                                onClick = {
                                    showTopMenu = false
                                    createKind = "album"
                                    showCreateAlbumDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Create playlist") },
                                onClick = {
                                    showTopMenu = false
                                    createKind = "playlist"
                                    showCreateAlbumDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // 4 Sub-tabs: Timeline | Albums | Videos | Playlists
            val tabs = listOf(
                stringResource(R.string.media_tab_timeline),
                stringResource(R.string.media_tab_albums),
                stringResource(R.string.media_tab_videos),
                stringResource(R.string.media_tab_playlists)
            )
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = KadamBackground,
                contentColor = KadamTextPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        height = 2.5.dp,
                        color = KadamRed
                    )
                },
                divider = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(KadamDivider)
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            selectedTab = idx
                            selectedAlbum = null
                        },
                        text = {
                            Text(
                                text = title,
                                maxLines = 1,
                                fontSize = 14.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selectedTab == idx) KadamTextPrimary else KadamTextSecondary
                            )
                        },
                        modifier = Modifier.testTag("media_tab_$idx")
                    )
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search photos and videos...", color = KadamTextSecondary) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            searchQuery = ""
                            showSearch = false
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = KadamTextSecondary)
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
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            when (selectedTab) {
                0 -> {
                    // Timeline Tab
                    if (!cameraUploadsEnabled && !hideCameraBanner) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = KadamTextSecondary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.camera_upload_banner),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadamTextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.enable_camera_uploads),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.Underline
                                    ),
                                    color = KadamLinkBlue,
                                    modifier = Modifier
                                        .clickable(onClick = onEnableCameraUploads)
                                        .testTag("enable_camera_uploads_link")
                                )
                            }
                            IconButton(
                                onClick = onDismissCameraBanner,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss banner",
                                    tint = KadamTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (mediaFiles.isEmpty()) {
                        EmptyMediaState(
                            icon = Icons.Outlined.PhotoLibrary,
                            title = "No photos or videos yet",
                            subtitle = "Upload photos and videos to browse your Kadam Cloud timeline.",
                            buttonLabel = "Upload media",
                            onAction = onPickMediaToUpload
                        )
                    } else {
                        val grouped = remember(mediaFiles, uiState.mediaGrouping) {
                            when (uiState.mediaGrouping) {
                                MediaTimelineGrouping.YEARS -> mediaFiles.groupBy {
                                    FormatUtils.formatYearHeader(it.createdAt)
                                }
                                MediaTimelineGrouping.MONTHS, MediaTimelineGrouping.ALL -> mediaFiles.groupBy {
                                    FormatUtils.formatMonthYearHeader(it.createdAt)
                                }
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(bottom = 110.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            grouped.forEach { (header, groupItems) ->
                                item(span = { GridItemSpan(3) }) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = header,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KadamTextPrimary
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = null,
                                            tint = KadamTextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                items(groupItems, key = { it.id }) { media ->
                                    LaunchedEffect(media.id) {
                                        onEnsureSignedUrl(media)
                                    }
                                    MediaGridTile(
                                        file = media,
                                        signedUrl = uiState.signedUrls[media.id],
                                        onClick = { onFileClick(media) }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Albums Tab
                    val albums = uiState.albums.filter { it.kind == "album" }
                    if (selectedAlbum != null) {
                        val itemIds = uiState.albumItems.filter { it.albumId == selectedAlbum!!.id }.map { it.fileId }.toSet()
                        val albumPhotos = mediaFiles.filter { it.id in itemIds }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedAlbum!!.name} (${albumPhotos.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = KadamTextPrimary
                                )
                                Text(
                                    text = "Back to Albums",
                                    color = KadamLinkBlue,
                                    modifier = Modifier.clickable { selectedAlbum = null }
                                )
                            }
                            if (albumPhotos.isEmpty()) {
                                EmptyMediaState(
                                    icon = Icons.Filled.Collections,
                                    title = "Album is empty",
                                    subtitle = "Open any photo or video menu (⋮) and choose Add to Album.",
                                    buttonLabel = "Upload photo",
                                    onAction = onPickMediaToUpload
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    contentPadding = PaddingValues(bottom = 96.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    items(albumPhotos, key = { it.id }) { file ->
                                        MediaGridTile(
                                            file = file,
                                            signedUrl = uiState.signedUrls[file.id],
                                            onClick = { onFileClick(file) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                Button(
                                    onClick = {
                                        createKind = "album"
                                        showCreateAlbumDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KadamWhiteAction,
                                        contentColor = KadamOnWhiteAction
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Create album", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (albums.isEmpty()) {
                                item {
                                    Text(
                                        text = "Group your cloud photos into private albums.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KadamTextSecondary,
                                        modifier = Modifier.padding(top = 12.dp)
                                    )
                                }
                            } else {
                                items(albums, key = { it.id }) { album ->
                                    val count = uiState.albumItems.count { it.albumId == album.id }
                                    Surface(
                                        color = KadamSurfaceCard,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedAlbum = album }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Collections,
                                                contentDescription = null,
                                                tint = KadamRed,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(album.name, style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                                                Text("$count items", style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Videos Tab
                    if (videoFiles.isEmpty()) {
                        EmptyMediaState(
                            icon = Icons.Filled.Videocam,
                            title = "No videos yet",
                            subtitle = "Videos you upload to Kadam Cloud will appear here.",
                            buttonLabel = "Upload video",
                            onAction = onPickMediaToUpload
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(videoFiles, key = { it.id }) { video ->
                                LaunchedEffect(video.id) { onEnsureSignedUrl(video) }
                                MediaGridTile(
                                    file = video,
                                    signedUrl = uiState.signedUrls[video.id],
                                    onClick = { onFileClick(video) }
                                )
                            }
                        }
                    }
                }

                3 -> {
                    // Playlists Tab
                    val playlists = uiState.albums.filter { it.kind == "playlist" }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Button(
                                onClick = {
                                    createKind = "playlist"
                                    showCreateAlbumDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KadamWhiteAction,
                                    contentColor = KadamOnWhiteAction
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.QueueMusic, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create playlist", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (playlists.isNotEmpty()) {
                            items(playlists, key = { it.id }) { pl ->
                                val count = uiState.albumItems.count { it.albumId == pl.id }
                                Surface(
                                    color = KadamSurfaceCard,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = KadamRed)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(pl.name, style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
                                            Text("$count tracks", style = MaterialTheme.typography.bodySmall, color = KadamTextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                        if (audioAndVideo.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Audio & Video Library",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KadamTextPrimary,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            items(audioAndVideo, key = { "pl_${it.id}" }) { media ->
                                FileListRow(
                                    file = media,
                                    signedUrl = uiState.signedUrls[media.id],
                                    onClick = { onFileClick(media) },
                                    onMoreClick = { onFileMoreClick(media) }
                                )
                            }
                        } else if (playlists.isEmpty()) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp)
                                ) {
                                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = KadamTextSecondary, modifier = Modifier.size(48.dp))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("No audio or video playlists yet", color = KadamTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Years | Months | All Pill Selector on Timeline tab (matches screenshot 5)
        if (selectedTab == 0) {
            Surface(
                color = Color(0xFF28282B),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimelinePillButton(
                        label = "Years",
                        selected = uiState.mediaGrouping == MediaTimelineGrouping.YEARS,
                        onClick = { onGroupingChange(MediaTimelineGrouping.YEARS) }
                    )
                    TimelinePillButton(
                        label = "Months",
                        selected = uiState.mediaGrouping == MediaTimelineGrouping.MONTHS,
                        onClick = { onGroupingChange(MediaTimelineGrouping.MONTHS) }
                    )
                    TimelinePillButton(
                        label = "All",
                        selected = uiState.mediaGrouping == MediaTimelineGrouping.ALL,
                        onClick = { onGroupingChange(MediaTimelineGrouping.ALL) }
                    )
                }
            }
        }
    }

    if (showCreateAlbumDialog) {
        TextInputModal(
            title = if (createKind == "playlist") "New playlist" else "New album",
            placeholder = if (createKind == "playlist") "Playlist name" else "Album name",
            confirmLabel = "Create",
            onDismiss = { showCreateAlbumDialog = false },
            onConfirm = { name ->
                showCreateAlbumDialog = false
                onCreateAlbum(name, createKind)
            }
        )
    }
}

@Composable
private fun MediaGridTile(
    file: CloudFile,
    signedUrl: String?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(KadamSurfaceElevated)
            .clickable(onClick = onClick)
            .testTag("media_tile_${file.id}")
    ) {
        if (!signedUrl.isNullOrBlank()) {
            AsyncImage(
                model = signedUrl,
                contentDescription = file.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (file.category == "video") {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                Text(
                    text = FormatUtils.formatDuration(file.durationSeconds),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun TimelinePillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) KadamWhiteAction else Color.Transparent,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) KadamOnWhiteAction else KadamTextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun EmptyMediaState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = KadamTextSecondary, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = KadamTextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = KadamTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = KadamWhiteAction,
                contentColor = KadamOnWhiteAction
            ),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(buttonLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}
