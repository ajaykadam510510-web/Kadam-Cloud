package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CloudFile
import com.example.data.model.HomeCustomizationSettings
import com.example.data.model.HomeSectionType
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.data.model.ViewedLinkRecord
import com.example.ui.HomeQuickFilter
import com.example.ui.KadamCloudUiState
import com.example.ui.components.FileListRow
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
fun HomeScreen(
    uiState: KadamCloudUiState,
    transfers: List<TransferTask>,
    usedBytes: Long,
    hideRecentActivity: Boolean = false,
    homeCustomization: HomeCustomizationSettings = HomeCustomizationSettings(),
    viewedLinks: List<ViewedLinkRecord> = emptyList(),
    fileLabels: Map<String, String> = emptyMap(),
    onSearchQueryChange: (String) -> Unit,
    onQuickFilterClick: (HomeQuickFilter) -> Unit,
    onOpenCustomiseHome: () -> Unit = {},
    onSetHideRecentActivity: (Boolean) -> Unit = {},
    onOpenChats: () -> Unit = {},
    onOpenSharedItems: () -> Unit,
    onOpenLinkClick: () -> Unit = {},
    onOpenViewedLink: (ViewedLinkRecord) -> Unit = {},
    onOpenStorage: () -> Unit,
    onUploadClick: () -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit,
    onOpenTransfers: () -> Unit,
    onRetryTransfer: (String) -> Unit,
    onCameraUploadsClick: () -> Unit,
    onAddSyncClick: () -> Unit,
    onScanDocClick: () -> Unit,
    onCreateAlbumClick: () -> Unit,
    onRefresh: () -> Unit
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var showRecentsMenu by remember { mutableStateOf(false) }

    val displayName = uiState.profile?.fullName?.takeIf { it.isNotBlank() } ?: "Ajay"
    val firstName = displayName.substringBefore(" ")
    val quotaBytes = uiState.quotaBytes.coerceAtLeast(1L)
    val usedFraction = (usedBytes.toFloat() / quotaBytes.toFloat()).coerceIn(0f, 1f)

    val filteredFiles = remember(uiState.activeFiles, uiState.homeQuickFilter, uiState.searchQuery) {
        val base = when (uiState.homeQuickFilter) {
            HomeQuickFilter.ALL -> uiState.activeFiles
            HomeQuickFilter.FAVOURITES -> uiState.activeFiles.filter { it.isFavourite }
            HomeQuickFilter.AUDIO -> uiState.activeFiles.filter { it.category == "audio" }
            HomeQuickFilter.OFFLINE -> uiState.activeFiles.filter { it.isOffline }
        }.sortedByDescending { it.updatedAt.ifBlank { it.createdAt } }
        val q = uiState.searchQuery.trim()
        if (q.isBlank()) base else base.filter { it.name.contains(q, ignoreCase = true) }
    }

    val unfinishedTransfers = remember(transfers) {
        transfers.filter {
            it.status == TransferStatus.IN_PROGRESS ||
                it.status == TransferStatus.QUEUED ||
                it.status == TransferStatus.FAILED
        }
    }
    val recentlyOpened = remember(uiState.activeFiles) {
        uiState.activeFiles
            .filter { !it.lastOpenedAt.isNullOrBlank() }
            .sortedByDescending { it.lastOpenedAt ?: "" }
            .take(3)
    }

    val combinedViewedLinks = remember(viewedLinks, uiState.sharedLinks) {
        val byUrl = LinkedHashMap<String, ViewedLinkRecord>()
        viewedLinks.forEach { byUrl[it.url] = it }
        uiState.sharedLinks.forEach { link ->
            if (!byUrl.containsKey(link.signedUrl)) {
                byUrl[link.signedUrl] = ViewedLinkRecord(
                    id = "shared_${link.id}",
                    title = link.itemName,
                    url = link.signedUrl,
                    viewedAtLabel = FormatUtils.formatShortDate(link.createdAt)
                )
            }
        }
        byUrl.values.take(3)
    }

    val showRecents = (homeCustomization.showRecents && !hideRecentActivity) || uiState.homeQuickFilter != HomeQuickFilter.ALL

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Top Header
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.nav_home),
                    style = MaterialTheme.typography.headlineLarge,
                    color = KadamTextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search files",
                            tint = KadamTextPrimary
                        )
                    }
                    IconButton(
                        onClick = onOpenCustomiseHome,
                        modifier = Modifier.testTag("home_filter_button")
                    ) {
                        VerticalSlidersIcon(
                            tint = KadamTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (showSearchBar) {
            item(key = "home_search_bar") {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search Kadam Cloud files...", color = KadamTextSecondary) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            onSearchQueryChange("")
                            showSearchBar = false
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close search", tint = KadamTextSecondary)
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
                        .testTag("home_search_input")
                )
            }
        }

        // Fixed section 1: Shortcuts
        if (homeCustomization.showShortcuts) {
            item(key = "home_shortcuts") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickFilterPill(
                        icon = Icons.Outlined.FavoriteBorder,
                        label = "Favourites",
                        selected = uiState.homeQuickFilter == HomeQuickFilter.FAVOURITES,
                        onClick = { onQuickFilterClick(HomeQuickFilter.FAVOURITES) },
                        tag = "chip_favourites"
                    )
                    QuickFilterPill(
                        icon = Icons.Outlined.MusicNote,
                        label = "Audio",
                        selected = uiState.homeQuickFilter == HomeQuickFilter.AUDIO,
                        onClick = { onQuickFilterClick(HomeQuickFilter.AUDIO) },
                        tag = "chip_audio"
                    )
                    QuickFilterPill(
                        icon = Icons.Outlined.ArrowCircleDown,
                        label = "Offline",
                        selected = uiState.homeQuickFilter == HomeQuickFilter.OFFLINE,
                        onClick = { onQuickFilterClick(HomeQuickFilter.OFFLINE) },
                        tag = "chip_offline"
                    )
                    QuickFilterPill(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        label = "Chat",
                        selected = false,
                        onClick = onOpenChats,
                        tag = "chip_chat"
                    )
                    QuickFilterPill(
                        icon = Icons.Outlined.Link,
                        label = "Shared",
                        selected = false,
                        onClick = onOpenSharedItems,
                        tag = "chip_shared"
                    )
                }
            }
        }

        // Fixed section 2: My account
        if (homeCustomization.showMyAccount) {
            item(key = "home_my_account") {
                Surface(
                    color = KadamSurfaceCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clickable(onClick = onOpenStorage)
                        .testTag("home_storage_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            UserAvatarBadge(
                                fullName = displayName,
                                size = 44.dp,
                                avatarUrl = uiState.avatarSignedUrl
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hi $firstName!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KadamTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = uiState.profile?.plan ?: "Free",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadamTextSecondary
                                )
                                Text(
                                    text = "${FormatUtils.formatBytes(usedBytes)} of ${FormatUtils.formatBytes(quotaBytes)} used",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = KadamTextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open storage",
                                tint = KadamTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { usedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = KadamStorageGreen,
                            trackColor = Color(0xFF3A3A3D)
                        )
                    }
                }
            }
        }

        // Reorderable sections rendered in user-customized order
        homeCustomization.sectionOrder.forEach { section ->
            when (section) {
                HomeSectionType.RECENTS -> if (showRecents) {
                    item(key = "sec_recents_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val sectionTitle = when (uiState.homeQuickFilter) {
                                HomeQuickFilter.ALL -> "Recents"
                                HomeQuickFilter.FAVOURITES -> "Favourites"
                                HomeQuickFilter.AUDIO -> "Audio files"
                                HomeQuickFilter.OFFLINE -> "Offline files"
                            }
                            Text(
                                text = sectionTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = KadamTextPrimary
                            )
                            Box {
                                IconButton(onClick = { showRecentsMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "Recents options",
                                        tint = KadamTextSecondary
                                    )
                                }
                                DropdownMenu(
                                    expanded = showRecentsMenu,
                                    onDismissRequest = { showRecentsMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Upload files") },
                                        onClick = {
                                            showRecentsMenu = false
                                            onUploadClick()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Refresh activity") },
                                        onClick = {
                                            showRecentsMenu = false
                                            onRefresh()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(if (hideRecentActivity) "Show recent activity" else "Hide recent activity")
                                        },
                                        onClick = {
                                            showRecentsMenu = false
                                            onSetHideRecentActivity(!hideRecentActivity)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (filteredFiles.isEmpty()) {
                        item(key = "sec_recents_empty") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (uiState.homeQuickFilter == HomeQuickFilter.ALL) {
                                            stringResource(R.string.recents_empty)
                                        } else {
                                            "No files match this filter yet"
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = KadamTextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Upload",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        color = KadamTextPrimary,
                                        modifier = Modifier
                                            .clickable(onClick = onUploadClick)
                                            .padding(vertical = 4.dp)
                                            .testTag("recents_upload_link")
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Image(
                                    painter = painterResource(id = R.drawable.img_recents_clock_1796537397297),
                                    contentDescription = "Recent activity illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    } else {
                        items(filteredFiles.take(5), key = { "rec_${it.id}" }) { file ->
                            FileListRow(
                                file = file,
                                signedUrl = uiState.signedUrls[file.id],
                                label = fileLabels[file.id],
                                onClick = { onFileClick(file) },
                                onMoreClick = { onFileMoreClick(file) }
                            )
                        }
                    }
                }

                HomeSectionType.CONTINUE -> if (homeCustomization.showContinue) {
                    item(key = "sec_continue_header") {
                        Text(
                            text = "Continue where you left off",
                            style = MaterialTheme.typography.titleLarge,
                            color = KadamTextPrimary,
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 10.dp)
                        )
                    }

                    if (unfinishedTransfers.isEmpty() && recentlyOpened.isEmpty()) {
                        item(key = "sec_continue_empty") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.continue_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KadamTextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Image(
                                    painter = painterResource(id = R.drawable.img_continue_puzzle_1796537397933),
                                    contentDescription = "Continue where you left off illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    } else {
                        items(unfinishedTransfers.take(3), key = { "tr_${it.id}" }) { task ->
                            Surface(
                                color = KadamSurfaceCard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clickable {
                                        if (task.status == TransferStatus.FAILED) onRetryTransfer(task.id)
                                        else onOpenTransfers()
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = task.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = KadamTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (task.status == TransferStatus.FAILED) "Retry" else "${(task.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (task.status == TransferStatus.FAILED) KadamRed else KadamStorageGreen
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { task.progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = if (task.status == TransferStatus.FAILED) KadamRed else KadamStorageGreen,
                                        trackColor = KadamSurfaceElevated
                                    )
                                }
                            }
                        }
                        if (unfinishedTransfers.isEmpty()) {
                            items(recentlyOpened, key = { "open_${it.id}" }) { file ->
                                FileListRow(
                                    file = file,
                                    signedUrl = uiState.signedUrls[file.id],
                                    label = fileLabels[file.id],
                                    onClick = { onFileClick(file) },
                                    onMoreClick = { onFileMoreClick(file) }
                                )
                            }
                        }
                    }
                }

                HomeSectionType.DO_MORE -> if (homeCustomization.showDoMore) {
                    item(key = "sec_do_more") {
                        Text(
                            text = stringResource(R.string.do_more_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = KadamTextPrimary,
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 26.dp, bottom = 14.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DoMoreCircleAction(
                                icon = Icons.Outlined.PhotoCamera,
                                label = "Camera uploads",
                                onClick = onCameraUploadsClick,
                                tag = "action_camera_uploads"
                            )
                            DoMoreCircleAction(
                                icon = Icons.Rounded.Sync,
                                label = "Add sync",
                                onClick = onAddSyncClick,
                                tag = "action_add_sync"
                            )
                            DoMoreCircleAction(
                                icon = Icons.Outlined.DocumentScanner,
                                label = "Scan doc",
                                onClick = onScanDocClick,
                                tag = "action_scan_doc"
                            )
                            DoMoreCircleAction(
                                icon = Icons.Outlined.AddPhotoAlternate,
                                label = "Create album",
                                onClick = onCreateAlbumClick,
                                tag = "action_create_album"
                            )
                        }
                    }
                }

                HomeSectionType.VIEWED_LINKS -> if (homeCustomization.showViewedLinks) {
                    item(key = "sec_viewed_links_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 14.dp, top = 26.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Viewed links",
                                style = MaterialTheme.typography.titleLarge,
                                color = KadamTextPrimary
                            )
                            Text(
                                text = "Open link",
                                style = MaterialTheme.typography.labelLarge,
                                color = KadamTextSecondary,
                                modifier = Modifier
                                    .clickable(onClick = onOpenLinkClick)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (combinedViewedLinks.isEmpty()) {
                        item(key = "sec_viewed_links_empty") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Links you open or share will appear here",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KadamTextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        items(combinedViewedLinks, key = { "vlink_${it.id}" }) { record ->
                            Surface(
                                color = KadamSurfaceCard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clickable { onOpenViewedLink(record) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(KadamSurfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Link,
                                            contentDescription = null,
                                            tint = KadamTextPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = record.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = KadamTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (record.viewedAtLabel.isNotBlank()) {
                                                "${record.viewedAtLabel} · ${record.url}"
                                            } else {
                                                record.url
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KadamTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open link",
                                        tint = KadamTextSecondary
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
private fun VerticalSlidersIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.semantics { contentDescription = "Customise Home" }
    ) {
        val strokePx = 1.9.dp.toPx()
        val leftX = size.width * 0.30f
        val rightX = size.width * 0.70f
        val topY = size.height * 0.14f
        val bottomY = size.height * 0.86f
        val knobRadius = 2.3.dp.toPx()
        val leftKnobY = size.height * 0.66f
        val rightKnobY = size.height * 0.34f

        // Left vertical track (split around knob)
        drawLine(
            color = tint,
            start = Offset(leftX, topY),
            end = Offset(leftX, leftKnobY - knobRadius),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(leftX, leftKnobY + knobRadius),
            end = Offset(leftX, bottomY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tint,
            radius = knobRadius,
            center = Offset(leftX, leftKnobY),
            style = Stroke(width = strokePx)
        )

        // Right vertical track (split around knob)
        drawLine(
            color = tint,
            start = Offset(rightX, topY),
            end = Offset(rightX, rightKnobY - knobRadius),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(rightX, rightKnobY + knobRadius),
            end = Offset(rightX, bottomY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = tint,
            radius = knobRadius,
            center = Offset(rightX, rightKnobY),
            style = Stroke(width = strokePx)
        )
    }
}

@Composable
private fun QuickFilterPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        color = if (selected) KadamRed.copy(alpha = 0.2f) else Color(0xFF262629),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (selected) Modifier.border(1.dp, KadamRed, RoundedCornerShape(20.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) KadamRed else KadamTextPrimary,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = KadamTextPrimary,
                fontSize = 13.5.sp
            )
        }
    }
}

@Composable
private fun DoMoreCircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 78.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(KadamWhiteAction),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = KadamOnWhiteAction,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = KadamTextPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}
