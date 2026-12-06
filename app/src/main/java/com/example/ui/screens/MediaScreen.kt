package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Quickreply
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.MediaGridSize
import com.example.data.model.MediaTimelineGrouping
import com.example.data.model.SortDirection
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.data.model.TransferType
import com.example.ui.KadamCloudUiState
import com.example.ui.components.FileListRow
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamLinkBlue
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
import com.example.util.MediaFilterUtils
import com.example.util.VideoDurationFilter
import com.example.util.VideoSortField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaScreen(
    uiState: KadamCloudUiState,
    transfers: List<TransferTask> = emptyList(),
    fileLabels: Map<String, String> = emptyMap(),
    cameraUploadsEnabled: Boolean,
    hasCameraFolderLinked: Boolean = true,
    hideCameraBanner: Boolean,
    gallerySubfolders: Boolean = true,
    onEnableCameraUploads: () -> Unit,
    onSelectCameraFolder: () -> Unit = onEnableCameraUploads,
    onRunCameraBackupNow: () -> Unit = {},
    onOpenCameraUploadsSettings: () -> Unit = onEnableCameraUploads,
    onDismissCameraBanner: () -> Unit,
    onPickMediaToUpload: () -> Unit,
    onGroupingChange: (MediaTimelineGrouping) -> Unit,
    onEnsureSignedUrl: (CloudFile) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit,
    onCreateAlbum: (String, String) -> Unit,
    onCancelTransfer: (String) -> Unit = {},
    onRetryTransfer: (String) -> Unit = {},
    onClearCompletedTransfers: () -> Unit = {},
    onBatchDownload: (List<CloudFile>) -> Unit = {},
    onBatchShareLink: (List<CloudFile>) -> Unit = {},
    onBatchShare: (List<CloudFile>) -> Unit = {},
    onBatchSendToChat: (List<CloudFile>) -> Unit = {},
    onBatchMove: (List<CloudFile>) -> Unit = {},
    onBatchCopy: (List<CloudFile>) -> Unit = {},
    onBatchToggleFavourite: (List<CloudFile>, Boolean) -> Unit = { _, _ -> },
    onBatchToggleOffline: (List<CloudFile>, Boolean) -> Unit = { _, _ -> },
    onBatchLabel: (List<CloudFile>) -> Unit = {},
    onBatchAddToAlbum: (List<CloudFile>) -> Unit = {},
    onBatchHideProOnly: () -> Unit = {},
    onBatchTrash: (List<CloudFile>) -> Unit = {},
    onSelectionModeChange: (Boolean) -> Unit = {},
    onOverlayScreenChange: (Boolean) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSearch by remember { mutableStateOf(false) }
    var showProgressScreen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showTopMenu by remember { mutableStateOf(false) }
    var gridSize by remember { mutableStateOf(MediaGridSize.DEFAULT) }
    var gridMenuHeaderKey by remember { mutableStateOf<String?>(null) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var createKind by remember { mutableStateOf("album") }
    var selectedAlbum by remember { mutableStateOf<MediaAlbum?>(null) }

    // Videos tab filters & sort
    var locationFilterKey by remember { mutableStateOf(MediaFilterUtils.LOCATION_ALL) }
    var durationFilter by remember { mutableStateOf(VideoDurationFilter.ALL) }
    var videoSortField by remember { mutableStateOf(VideoSortField.NAME) }
    var videoSortDir by remember { mutableStateOf(SortDirection.ASC) }
    var showLocationMenu by remember { mutableStateOf(false) }
    var showDurationMenu by remember { mutableStateOf(false) }
    var showVideoSortMenu by remember { mutableStateOf(false) }

    // Multi-selection state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedFileIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMultiMoreSheet by remember { mutableStateOf(false) }
    var showRecentMediaSheet by remember { mutableStateOf(false) }

    fun exitSelection() {
        isSelectionMode = false
        selectedFileIds = emptySet()
        showMultiMoreSheet = false
    }

    fun toggleFileSelection(fileId: String) {
        val next = if (fileId in selectedFileIds) selectedFileIds - fileId else selectedFileIds + fileId
        selectedFileIds = next
        if (next.isEmpty()) {
            isSelectionMode = false
        } else {
            isSelectionMode = true
        }
    }

    fun toggleGroupSelection(groupItems: List<CloudFile>) {
        val ids = groupItems.map { it.id }.toSet()
        if (ids.isEmpty()) return
        val allSelected = ids.all { it in selectedFileIds }
        val next = if (allSelected) selectedFileIds - ids else selectedFileIds + ids
        selectedFileIds = next
        isSelectionMode = true
    }

    BackHandler(enabled = isSelectionMode) {
        exitSelection()
    }

    LaunchedEffect(isSelectionMode) {
        onSelectionModeChange(isSelectionMode)
    }

    LaunchedEffect(showSearch, showProgressScreen) {
        onOverlayScreenChange(showSearch || showProgressScreen)
    }

    val allMediaBase = remember(uiState.activeFiles, gallerySubfolders) {
        uiState.activeFiles.filter {
            (it.category == "image" || it.category == "video") && (gallerySubfolders || it.folderId == null)
        }
    }
    val mediaFiles = remember(allMediaBase, searchQuery) {
        if (searchQuery.isBlank()) allMediaBase
        else allMediaBase.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val uploadTransfers = remember(transfers) {
        transfers.filter { it.type == TransferType.UPLOAD }
    }
    val activeUploadTransfers = remember(uploadTransfers) {
        uploadTransfers.filter {
            it.status == TransferStatus.IN_PROGRESS || it.status == TransferStatus.QUEUED
        }
    }
    val allVideos = remember(mediaFiles) { mediaFiles.filter { it.category == "video" } }
    val filteredVideos = remember(allVideos, locationFilterKey, durationFilter, videoSortField, videoSortDir) {
        MediaFilterUtils.sortVideos(
            videos = MediaFilterUtils.filterVideos(allVideos, locationFilterKey, durationFilter),
            sortField = videoSortField,
            direction = videoSortDir
        )
    }
    val audioAndVideo = remember(uiState.activeFiles) {
        uiState.activeFiles.filter { it.category == "audio" || it.category == "video" }
    }
    val recentMedia = remember(uiState.activeFiles) {
        uiState.activeFiles
            .filter { it.category == "image" || it.category == "video" }
            .sortedByDescending { it.lastOpenedAt ?: it.updatedAt.ifBlank { it.createdAt } }
            .take(20)
    }

    val selectedFiles = remember(uiState.activeFiles, selectedFileIds) {
        uiState.activeFiles.filter { it.id in selectedFileIds }
    }

    val folderNameMap = remember(uiState.activeFolders) {
        uiState.activeFolders.associate { it.id to it.name }
    }
    val videoLocationOptions = remember(uiState.activeFolders) {
        uiState.activeFolders.sortedBy { it.name.lowercase() }
    }
    val selectedLocationLabel = when (locationFilterKey) {
        MediaFilterUtils.LOCATION_ALL -> "All locations"
        MediaFilterUtils.LOCATION_ROOT -> "Cloud drive"
        else -> folderNameMap[locationFilterKey] ?: "Folder"
    }

    if (showProgressScreen) {
        MediaUploadProgressScreen(
            uploadTransfers = uploadTransfers,
            cameraUploadsEnabled = cameraUploadsEnabled,
            hasCameraFolderLinked = hasCameraFolderLinked,
            onBack = { showProgressScreen = false },
            onOpenCameraUploadsSettings = {
                showProgressScreen = false
                onOpenCameraUploadsSettings()
            },
            onPickMediaToUpload = onPickMediaToUpload,
            onSelectCameraFolder = onSelectCameraFolder,
            onRunCameraBackupNow = onRunCameraBackupNow,
            onCancelTransfer = onCancelTransfer,
            onRetryTransfer = onRetryTransfer,
            onClearCompleted = onClearCompletedTransfers
        )
        return
    }

    if (showSearch && !isSelectionMode) {
        MediaSearchFullScreen(
            query = searchQuery,
            allMediaFiles = allMediaBase,
            albums = uiState.albums,
            albumItems = uiState.albumItems,
            signedUrls = uiState.signedUrls,
            onQueryChange = { searchQuery = it },
            onBack = {
                showSearch = false
                searchQuery = ""
            },
            onEnsureSignedUrl = onEnsureSignedUrl,
            onFileClick = onFileClick,
            onAlbumClick = { album ->
                showSearch = false
                searchQuery = ""
                selectedTab = if (album.kind == "playlist") 3 else 1
                selectedAlbum = album
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar (Selection Mode vs Normal Mode)
            if (isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { exitSelection() },
                            modifier = Modifier.testTag("media_selection_close")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close selection",
                                tint = KadamTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${selectedFileIds.size}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = KadamTextPrimary
                        )
                    }
                    val visibleFiles = when {
                        selectedTab == 1 && selectedAlbum != null -> {
                            val itemIds = uiState.albumItems.filter { it.albumId == selectedAlbum!!.id }.map { it.fileId }.toSet()
                            mediaFiles.filter { it.id in itemIds }
                        }
                        selectedTab == 2 -> filteredVideos
                        else -> mediaFiles
                    }
                    IconButton(
                        onClick = {
                            val allIds = visibleFiles.map { it.id }.toSet()
                            selectedFileIds = if (allIds.isNotEmpty() && allIds.all { it in selectedFileIds }) {
                                emptySet()
                            } else {
                                allIds
                            }
                        },
                        modifier = Modifier.testTag("media_selection_all")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SelectAll,
                            contentDescription = "Select all",
                            tint = KadamTextPrimary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 16.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_media),
                            style = MaterialTheme.typography.headlineLarge,
                            color = KadamTextPrimary
                        )
                        if (activeUploadTransfers.isNotEmpty()) {
                            Text(
                                text = "Uploading: ${activeUploadTransfers.size} ${if (activeUploadTransfers.size == 1) "item" else "items"} left",
                                fontSize = 13.5.sp,
                                color = KadamTextSecondary,
                                modifier = Modifier.testTag("media_uploading_subtitle")
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = { showRecentMediaSheet = true },
                            modifier = Modifier.testTag("media_recent_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = "Recent media",
                                tint = KadamTextPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                if (activeUploadTransfers.isNotEmpty()) {
                                    showProgressScreen = true
                                } else {
                                    onPickMediaToUpload()
                                }
                            },
                            modifier = Modifier.testTag("media_upload_icon")
                        ) {
                            MediaCameraUploadTopIcon(
                                cameraUploadsEnabled = cameraUploadsEnabled,
                                activeUploadsCount = activeUploadTransfers.size
                            )
                        }
                        IconButton(
                            onClick = { showSearch = true },
                            modifier = Modifier.testTag("media_search_icon")
                        ) {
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
                                    text = { Text("Select items") },
                                    onClick = {
                                        showTopMenu = false
                                        isSelectionMode = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Upload photos & videos") },
                                    onClick = {
                                        showTopMenu = false
                                        onPickMediaToUpload()
                                    }
                                )
                                if (cameraUploadsEnabled) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(if (hasCameraFolderLinked) "Back up camera folder" else "Link camera folder (DCIM)")
                                        },
                                        onClick = {
                                            showTopMenu = false
                                            if (hasCameraFolderLinked) onRunCameraBackupNow() else onSelectCameraFolder()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Upload progress") },
                                    onClick = {
                                        showTopMenu = false
                                        showProgressScreen = true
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
            }

            // 4 Sub-tabs: Timeline | Albums | Videos | Playlists
            val tabs = listOf(
                stringResource(R.string.media_tab_timeline),
                stringResource(R.string.media_tab_albums),
                stringResource(R.string.media_tab_videos),
                stringResource(R.string.media_tab_playlists)
            )
            if (!isSelectionMode) {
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
            }

            when (selectedTab) {
                0 -> {
                    // Timeline Tab
                    if (!isSelectionMode && !cameraUploadsEnabled && !hideCameraBanner) {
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
                    } else if (!isSelectionMode && cameraUploadsEnabled && !hasCameraFolderLinked && !hideCameraBanner) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = KadamRed,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Camera uploads is on. Select your device DCIM / Camera folder to upload automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadamTextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Select camera folder",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.Underline
                                    ),
                                    color = KadamLinkBlue,
                                    modifier = Modifier
                                        .clickable(onClick = onSelectCameraFolder)
                                        .testTag("select_camera_folder_banner_link")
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
                                MediaTimelineGrouping.MONTHS -> mediaFiles.groupBy {
                                    FormatUtils.formatMonthYearHeader(it.createdAt)
                                }
                                MediaTimelineGrouping.ALL -> mediaFiles.groupBy {
                                    FormatUtils.formatDayMonthYearHeader(it.createdAt)
                                }
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridSize.columns),
                            contentPadding = PaddingValues(bottom = 110.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            grouped.forEach { (header, groupItems) ->
                                val allGroupSelected = groupItems.isNotEmpty() && groupItems.all { it.id in selectedFileIds }
                                item(key = "hdr_$header", span = { GridItemSpan(gridSize.columns) }) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = isSelectionMode) {
                                                toggleGroupSelection(groupItems)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isSelectionMode) {
                                                SelectionCheckbox(
                                                    checked = allGroupSelected,
                                                    onClick = { toggleGroupSelection(groupItems) }
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                            }
                                            Text(
                                                text = header,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = KadamTextPrimary
                                            )
                                        }
                                        Box {
                                            Icon(
                                                imageVector = Icons.Filled.GridView,
                                                contentDescription = "Grid size",
                                                tint = KadamTextSecondary,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clickable { gridMenuHeaderKey = header }
                                                    .testTag("media_grid_size_button")
                                            )
                                            DropdownMenu(
                                                expanded = gridMenuHeaderKey == header,
                                                onDismissRequest = { gridMenuHeaderKey = null }
                                            ) {
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = "Grid size",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = KadamTextSecondary
                                                        )
                                                    },
                                                    enabled = false,
                                                    onClick = {}
                                                )
                                                MediaGridSize.entries.forEach { option ->
                                                    DropdownMenuItem(
                                                        text = { Text(option.label) },
                                                        leadingIcon = {
                                                            if (gridSize == option) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.Check,
                                                                    contentDescription = null,
                                                                    tint = KadamTextPrimary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        },
                                                        onClick = {
                                                            gridSize = option
                                                            gridMenuHeaderKey = null
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                items(groupItems, key = { it.id }) { media ->
                                    LaunchedEffect(media.id) {
                                        onEnsureSignedUrl(media)
                                    }
                                    MediaGridTile(
                                        file = media,
                                        signedUrl = uiState.signedUrls[media.id],
                                        isSelectionMode = isSelectionMode,
                                        isSelected = media.id in selectedFileIds,
                                        hasLabel = !fileLabels[media.id].isNullOrBlank(),
                                        onClick = {
                                            if (isSelectionMode) {
                                                toggleFileSelection(media.id)
                                            } else {
                                                onFileClick(media)
                                            }
                                        },
                                        onLongClick = {
                                            if (!isSelectionMode) {
                                                isSelectionMode = true
                                                selectedFileIds = selectedFileIds + media.id
                                            } else {
                                                toggleFileSelection(media.id)
                                            }
                                        }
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
                                    subtitle = "Open any photo or video menu (⋮) and choose Add to album.",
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
                                            isSelectionMode = isSelectionMode,
                                            isSelected = file.id in selectedFileIds,
                                            hasLabel = !fileLabels[file.id].isNullOrBlank(),
                                            onClick = {
                                                if (isSelectionMode) toggleFileSelection(file.id) else onFileClick(file)
                                            },
                                            onLongClick = {
                                                isSelectionMode = true
                                                selectedFileIds = selectedFileIds + file.id
                                            }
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
                    // Videos Tab matching screenshot (All locations / All durations / Name ↑ / Video list rows)
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Filter Pills Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                FilterDropdownPill(
                                    label = selectedLocationLabel,
                                    isActive = locationFilterKey != MediaFilterUtils.LOCATION_ALL,
                                    onClick = { showLocationMenu = true },
                                    testTag = "videos_filter_locations"
                                )
                                DropdownMenu(
                                    expanded = showLocationMenu,
                                    onDismissRequest = { showLocationMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All locations") },
                                        trailingIcon = {
                                            if (locationFilterKey == MediaFilterUtils.LOCATION_ALL) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = KadamRed, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                        onClick = {
                                            locationFilterKey = MediaFilterUtils.LOCATION_ALL
                                            showLocationMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Cloud drive (Root)") },
                                        trailingIcon = {
                                            if (locationFilterKey == MediaFilterUtils.LOCATION_ROOT) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = KadamRed, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                        onClick = {
                                            locationFilterKey = MediaFilterUtils.LOCATION_ROOT
                                            showLocationMenu = false
                                        }
                                    )
                                    videoLocationOptions.forEach { folder ->
                                        DropdownMenuItem(
                                            text = { Text(folder.name) },
                                            trailingIcon = {
                                                if (locationFilterKey == folder.id) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, tint = KadamRed, modifier = Modifier.size(16.dp))
                                                }
                                            },
                                            onClick = {
                                                locationFilterKey = folder.id
                                                showLocationMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            Box {
                                FilterDropdownPill(
                                    label = durationFilter.label,
                                    isActive = durationFilter != VideoDurationFilter.ALL,
                                    onClick = { showDurationMenu = true },
                                    testTag = "videos_filter_durations"
                                )
                                DropdownMenu(
                                    expanded = showDurationMenu,
                                    onDismissRequest = { showDurationMenu = false }
                                ) {
                                    VideoDurationFilter.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.label) },
                                            trailingIcon = {
                                                if (durationFilter == option) {
                                                    Icon(Icons.Filled.Check, contentDescription = null, tint = KadamRed, modifier = Modifier.size(16.dp))
                                                }
                                            },
                                            onClick = {
                                                durationFilter = option
                                                showDurationMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Sort Bar ("Name ↑")
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showVideoSortMenu = true }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("videos_sort_button")
                            ) {
                                Text(
                                    text = videoSortField.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KadamTextSecondary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (videoSortDir == SortDirection.ASC) {
                                        Icons.Filled.ArrowUpward
                                    } else {
                                        Icons.Filled.ArrowDownward
                                    },
                                    contentDescription = "Toggle sort direction",
                                    tint = KadamTextSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            videoSortDir = if (videoSortDir == SortDirection.ASC) {
                                                SortDirection.DESC
                                            } else {
                                                SortDirection.ASC
                                            }
                                        }
                                )
                            }
                            DropdownMenu(
                                expanded = showVideoSortMenu,
                                onDismissRequest = { showVideoSortMenu = false }
                            ) {
                                VideoSortField.entries.forEach { field ->
                                    DropdownMenuItem(
                                        text = { Text("Sort by ${field.label}") },
                                        trailingIcon = {
                                            if (videoSortField == field) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = KadamRed, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                        onClick = {
                                            if (videoSortField == field) {
                                                videoSortDir = if (videoSortDir == SortDirection.ASC) {
                                                    SortDirection.DESC
                                                } else {
                                                    SortDirection.ASC
                                                }
                                            } else {
                                                videoSortField = field
                                            }
                                            showVideoSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        if (filteredVideos.isEmpty()) {
                            val hasFilters = locationFilterKey != MediaFilterUtils.LOCATION_ALL ||
                                durationFilter != VideoDurationFilter.ALL
                            EmptyMediaState(
                                icon = Icons.Filled.Videocam,
                                title = if (hasFilters) "No matching videos" else "No videos yet",
                                subtitle = if (hasFilters) {
                                    "Adjust your location or duration filter to see more videos."
                                } else {
                                    "Videos you upload to Kadam Cloud will appear here."
                                },
                                buttonLabel = if (hasFilters) "Reset filters" else "Upload video",
                                onAction = {
                                    if (hasFilters) {
                                        locationFilterKey = MediaFilterUtils.LOCATION_ALL
                                        durationFilter = VideoDurationFilter.ALL
                                    } else {
                                        onPickMediaToUpload()
                                    }
                                }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredVideos, key = { it.id }) { video ->
                                    LaunchedEffect(video.id) { onEnsureSignedUrl(video) }
                                    VideoListItemRow(
                                        video = video,
                                        signedUrl = uiState.signedUrls[video.id],
                                        label = fileLabels[video.id],
                                        isSelectionMode = isSelectionMode,
                                        isSelected = video.id in selectedFileIds,
                                        onClick = {
                                            if (isSelectionMode) {
                                                toggleFileSelection(video.id)
                                            } else {
                                                onFileClick(video)
                                            }
                                        },
                                        onLongClick = {
                                            if (!isSelectionMode) {
                                                isSelectionMode = true
                                                selectedFileIds = selectedFileIds + video.id
                                            } else {
                                                toggleFileSelection(video.id)
                                            }
                                        },
                                        onMoreClick = { onFileMoreClick(video) }
                                    )
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Playlists Tab
                    val playlists = uiState.albums.filter { it.kind == "playlist" }
                    val activePlaylist = selectedAlbum?.takeIf { it.kind == "playlist" }
                    if (activePlaylist != null) {
                        val itemIds = uiState.albumItems.filter { it.albumId == activePlaylist.id }.map { it.fileId }.toSet()
                        val playlistTracks = audioAndVideo.filter { it.id in itemIds }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activePlaylist.name} (${playlistTracks.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = KadamTextPrimary
                                )
                                Text(
                                    text = "Back to Playlists",
                                    color = KadamLinkBlue,
                                    modifier = Modifier.clickable { selectedAlbum = null }
                                )
                            }
                            if (playlistTracks.isEmpty()) {
                                EmptyMediaState(
                                    icon = Icons.Filled.QueueMusic,
                                    title = "Playlist is empty",
                                    subtitle = "Open any audio or video menu (⋮) and choose Add to playlist.",
                                    buttonLabel = "Upload media",
                                    onAction = onPickMediaToUpload
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(bottom = 110.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(playlistTracks, key = { "plt_${it.id}" }) { media ->
                                        FileListRow(
                                            file = media,
                                            signedUrl = uiState.signedUrls[media.id],
                                            label = fileLabels[media.id],
                                            onClick = {
                                                if (isSelectionMode) toggleFileSelection(media.id) else onFileClick(media)
                                            },
                                            onMoreClick = { onFileMoreClick(media) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedAlbum = pl }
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
                                        label = fileLabels[media.id],
                                        onClick = {
                                            if (isSelectionMode) toggleFileSelection(media.id) else onFileClick(media)
                                        },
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
        }

        // Bottom Floating Bar: Multi-Selection Action Pill OR Timeline Grouping Pill
        if (isSelectionMode && selectedFiles.isNotEmpty()) {
            Surface(
                color = Color(0xFF28282B),
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .testTag("media_multi_select_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            onBatchDownload(selectedFiles)
                            exitSelection()
                        },
                        modifier = Modifier.testTag("multi_action_download")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = "Download",
                            tint = KadamTextPrimary
                        )
                    }
                    IconButton(
                        onClick = {
                            onBatchShare(selectedFiles)
                            exitSelection()
                        },
                        modifier = Modifier.testTag("multi_action_share")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share",
                            tint = KadamTextPrimary
                        )
                    }
                    IconButton(
                        onClick = {
                            onBatchSendToChat(selectedFiles)
                            exitSelection()
                        },
                        modifier = Modifier.testTag("multi_action_chat")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Quickreply,
                            contentDescription = "Send to chat",
                            tint = KadamTextPrimary
                        )
                    }
                    IconButton(
                        onClick = {
                            onBatchMove(selectedFiles)
                            exitSelection()
                        },
                        modifier = Modifier.testTag("multi_action_move")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenWith,
                            contentDescription = "Move",
                            tint = KadamTextPrimary
                        )
                    }
                    IconButton(
                        onClick = { showMultiMoreSheet = true },
                        modifier = Modifier.testTag("multi_action_more")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More actions",
                            tint = KadamTextPrimary
                        )
                    }
                }
            }
        } else if (selectedTab == 0 && !isSelectionMode) {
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

    if (showMultiMoreSheet && selectedFiles.isNotEmpty()) {
        val allFavourite = selectedFiles.all { it.isFavourite }
        val allOffline = selectedFiles.all { it.isOffline }
        val allVideoOrAudio = selectedFiles.all { it.category == "video" || it.category == "audio" }
        ModalBottomSheet(
            onDismissRequest = { showMultiMoreSheet = false },
            containerColor = KadamSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                MultiSelectSheetRow(Icons.Outlined.FileDownload, "Download") {
                    showMultiMoreSheet = false
                    onBatchDownload(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(Icons.Outlined.Link, "Share link") {
                    showMultiMoreSheet = false
                    onBatchShareLink(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(Icons.Outlined.Quickreply, "Send to chat") {
                    showMultiMoreSheet = false
                    onBatchSendToChat(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(Icons.Outlined.Share, "Share") {
                    showMultiMoreSheet = false
                    onBatchShare(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(
                    icon = if (allFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (allFavourite) "Remove from Favourites" else "Favourite",
                    tint = if (allFavourite) KadamRed else KadamTextPrimary
                ) {
                    showMultiMoreSheet = false
                    onBatchToggleFavourite(selectedFiles, !allFavourite)
                    exitSelection()
                }
                MultiSelectSheetRow(Icons.AutoMirrored.Outlined.Label, "Label") {
                    showMultiMoreSheet = false
                    onBatchLabel(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(
                    icon = if (allOffline) Icons.Filled.CloudDone else Icons.Outlined.CloudDownload,
                    label = if (allOffline) "Remove offline copy" else "Copy to offline",
                    tint = if (allOffline) KadamStorageGreen else KadamTextPrimary
                ) {
                    showMultiMoreSheet = false
                    onBatchToggleOffline(selectedFiles, !allOffline)
                    exitSelection()
                }
                MultiSelectSheetRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = "Hide",
                    trailingIcon = Icons.Outlined.HelpOutline
                ) {
                    showMultiMoreSheet = false
                    onBatchHideProOnly()
                }
                MultiSelectSheetRow(
                    icon = Icons.Outlined.AddPhotoAlternate,
                    label = if (allVideoOrAudio) "Add to playlist" else "Add to album"
                ) {
                    showMultiMoreSheet = false
                    onBatchAddToAlbum(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(Icons.Filled.OpenWith, "Move") {
                    showMultiMoreSheet = false
                    onBatchMove(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(Icons.Outlined.ContentCopy, "Copy") {
                    showMultiMoreSheet = false
                    onBatchCopy(selectedFiles)
                    exitSelection()
                }
                MultiSelectSheetRow(
                    icon = Icons.Outlined.Delete,
                    label = "Move to Rubbish bin",
                    tint = KadamRed
                ) {
                    showMultiMoreSheet = false
                    onBatchTrash(selectedFiles)
                    exitSelection()
                }
            }
        }
    }

    if (showRecentMediaSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRecentMediaSheet = false },
            containerColor = KadamSurface
        ) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Recent media",
                    style = MaterialTheme.typography.titleLarge,
                    color = KadamTextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                if (recentMedia.isEmpty()) {
                    Text(
                        text = "No recently opened or uploaded media yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KadamTextSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        items(recentMedia, key = { "rec_${it.id}" }) { media ->
                            FileListRow(
                                file = media,
                                signedUrl = uiState.signedUrls[media.id],
                                label = fileLabels[media.id],
                                onClick = {
                                    showRecentMediaSheet = false
                                    onFileClick(media)
                                },
                                onMoreClick = {
                                    showRecentMediaSheet = false
                                    onFileMoreClick(media)
                                }
                            )
                        }
                    }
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
private fun FilterDropdownPill(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (isActive) KadamSurfaceElevated else Color(0xFF232326),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (isActive) Modifier.border(1.dp, KadamRed.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = KadamTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = KadamTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoListItemRow(
    video: CloudFile,
    signedUrl: String?,
    label: String?,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) KadamSurfaceElevated.copy(alpha = 0.7f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("video_row_${video.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(116.dp)
                .height(66.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(KadamSurfaceElevated)
                .then(
                    if (isSelected) Modifier.border(2.dp, Color(0xFFE7DFCF), RoundedCornerShape(8.dp))
                    else Modifier
                )
        ) {
            if (!signedUrl.isNullOrBlank()) {
                AsyncImage(
                    model = signedUrl,
                    contentDescription = video.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = KadamTextSecondary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                )
            }

            // Centered translucent white play circle matching screenshot
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color(0xFF1A1A1D),
                    modifier = Modifier.size(16.dp)
                )
            }

            // Bottom-right dark duration badge
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            ) {
                Text(
                    text = FormatUtils.formatDuration(video.durationSeconds),
                    fontSize = 11.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                ) {
                    SelectionCheckbox(checked = isSelected, onClick = onClick)
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.name,
                style = MaterialTheme.typography.titleMedium,
                color = KadamTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = FormatUtils.formatBytes(video.sizeBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = KadamTextSecondary,
                    maxLines = 1
                )
                if (video.isFavourite) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Favourite",
                        tint = KadamRed,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (video.isOffline) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = "Offline",
                        tint = KadamStorageGreen,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (!label.isNullOrBlank()) {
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
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("video_more_${video.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Video options",
                tint = KadamTextSecondary
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridTile(
    file: CloudFile,
    signedUrl: String?,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    hasLabel: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(KadamSurfaceElevated)
            .then(
                if (isSelected) Modifier.border(2.5.dp, Color(0xFFE7DFCF))
                else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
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
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                SelectionCheckbox(checked = isSelected, onClick = onClick)
            }
        }
        if (hasLabel) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(KadamRed)
            )
        }
        if (file.category == "video") {
            if (!isSelectionMode) {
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
private fun SelectionCheckbox(
    checked: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (checked) Color(0xFFE7DFCF) else Color.Black.copy(alpha = 0.35f))
            .border(
                width = 1.6.dp,
                color = if (checked) Color(0xFFE7DFCF) else Color(0xFFB5B5BA),
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = Color(0xFF1A1A1D),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun MultiSelectSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = KadamTextPrimary,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("multi_sheet_${label.lowercase().replace(' ', '_')}"),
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
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = KadamTextSecondary,
                modifier = Modifier.size(20.dp)
            )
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
    icon: ImageVector,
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
