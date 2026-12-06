package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.SortDirection
import com.example.data.model.SortField
import com.example.data.model.SyncConfig
import com.example.ui.KadamCloudUiState
import com.example.ui.components.FileGridCard
import com.example.ui.components.FileListRow
import com.example.ui.components.FolderGridCard
import com.example.ui.components.FolderListRow
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWarningAmber
import com.example.ui.theme.KadamWarningContainer
import com.example.ui.theme.KadamWhiteAction
import com.example.util.FormatUtils

@Composable
fun DriveScreen(
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    uiState: KadamCloudUiState,
    isGridMode: Boolean,
    hideSyncBanner: Boolean,
    breadcrumbs: List<CloudFolder>,
    fileLabels: Map<String, String> = emptyMap(),
    onNavigateUp: () -> Boolean,
    onOpenFolder: (String?) -> Unit,
    onFolderMoreClick: (CloudFolder) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit,
    onToggleGridMode: () -> Unit,
    onSortChange: (SortField, SortDirection) -> Unit,
    onToggleSortDirection: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCreateFolderClick: () -> Unit,
    onUploadClick: () -> Unit,
    onDismissSyncBanner: () -> Unit,
    onAddSyncClick: () -> Unit,
    onRunSyncNow: (SyncConfig) -> Unit,
    onToggleSync: (SyncConfig) -> Unit,
    onDeleteSync: (SyncConfig) -> Unit,
    onOpenSettings: () -> Unit
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    if (selectedTab == 0 && uiState.currentFolderId != null) {
        BackHandler {
            onNavigateUp()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 16.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (selectedTab == 0 && uiState.currentFolderId != null) {
                    IconButton(
                        onClick = { onNavigateUp() },
                        modifier = Modifier.testTag("drive_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Parent folder",
                            tint = KadamTextPrimary
                        )
                    }
                    Text(
                        text = breadcrumbs.lastOrNull()?.name ?: stringResource(R.string.nav_drive),
                        style = MaterialTheme.typography.headlineMedium,
                        color = KadamTextPrimary,
                        maxLines = 1
                    )
                } else {
                    Text(
                        text = stringResource(R.string.nav_drive),
                        style = MaterialTheme.typography.headlineLarge,
                        color = KadamTextPrimary
                    )
                }
            }
            if (selectedTab == 0) {
                IconButton(
                    onClick = { showSearchBar = !showSearchBar },
                    modifier = Modifier.testTag("drive_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search Drive",
                        tint = KadamTextPrimary
                    )
                }
            } else {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("drive_sync_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Sync settings",
                        tint = KadamTextPrimary
                    )
                }
            }
        }

        // Sub-tabs: Cloud drive | Syncs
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
            Tab(
                selected = selectedTab == 0,
                onClick = { onTabChange(0) },
                text = {
                    Text(
                        text = stringResource(R.string.drive_tab_cloud),
                        fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selectedTab == 0) KadamTextPrimary else KadamTextSecondary,
                        fontSize = 15.sp
                    )
                },
                modifier = Modifier.testTag("drive_tab_cloud")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { onTabChange(1) },
                text = {
                    Text(
                        text = stringResource(R.string.drive_tab_syncs),
                        fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selectedTab == 1) KadamTextPrimary else KadamTextSecondary,
                        fontSize = 15.sp
                    )
                },
                modifier = Modifier.testTag("drive_tab_syncs")
            )
        }

        if (selectedTab == 0) {
            if (showSearchBar) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search folders and files...", color = KadamTextSecondary) },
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
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (breadcrumbs.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cloud drive",
                        style = MaterialTheme.typography.bodySmall,
                        color = KadamTextSecondary,
                        modifier = Modifier.clickable { onOpenFolder(null) }
                    )
                    breadcrumbs.forEach { crumb ->
                        Text(
                            text = " / ",
                            style = MaterialTheme.typography.bodySmall,
                            color = KadamTextSecondary
                        )
                        Text(
                            text = crumb.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (crumb.id == uiState.currentFolderId) KadamTextPrimary else KadamTextSecondary,
                            fontWeight = if (crumb.id == uiState.currentFolderId) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.clickable { onOpenFolder(crumb.id) }
                        )
                    }
                }
            }

            // Sort & View Toggle Bar ("Name ↑" ... Grid icon)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSortMenu = true }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        val sortLabel = when (uiState.sortField) {
                            SortField.NAME -> "Name"
                            SortField.DATE -> "Date"
                            SortField.SIZE -> "Size"
                            SortField.TYPE -> "Type"
                        }
                        Text(
                            text = sortLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = KadamTextSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (uiState.sortDirection == SortDirection.ASC) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                            contentDescription = "Sort direction",
                            tint = KadamTextSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onToggleSortDirection() }
                        )
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        SortField.entries.forEach { field ->
                            DropdownMenuItem(
                                text = { Text("Sort by ${field.name.lowercase().replaceFirstChar { it.uppercase() }}") },
                                onClick = {
                                    showSortMenu = false
                                    onSortChange(field, uiState.sortDirection)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleGridMode,
                    modifier = Modifier.testTag("drive_view_toggle")
                ) {
                    Icon(
                        imageVector = if (isGridMode) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = if (isGridMode) "Switch to list view" else "Switch to grid view",
                        tint = KadamTextSecondary
                    )
                }
            }

            // Filtered & sorted folders and files in current folder
            val q = uiState.searchQuery.trim()
            val foldersInView = remember(uiState.activeFolders, uiState.currentFolderId, q, uiState.sortDirection) {
                val base = if (q.isBlank()) {
                    uiState.activeFolders.filter { it.parentId == uiState.currentFolderId }
                } else {
                    uiState.activeFolders.filter { it.name.contains(q, ignoreCase = true) }
                }
                if (uiState.sortDirection == SortDirection.ASC) base.sortedBy { it.name.lowercase() }
                else base.sortedByDescending { it.name.lowercase() }
            }

            val filesInView = remember(uiState.activeFiles, uiState.currentFolderId, q, uiState.sortField, uiState.sortDirection) {
                val base = if (q.isBlank()) {
                    uiState.activeFiles.filter { it.folderId == uiState.currentFolderId }
                } else {
                    uiState.activeFiles.filter { it.name.contains(q, ignoreCase = true) }
                }
                val comparator = when (uiState.sortField) {
                    SortField.NAME -> compareBy<CloudFile> { it.name.lowercase() }
                    SortField.DATE -> compareBy<CloudFile> { it.updatedAt }
                    SortField.SIZE -> compareBy<CloudFile> { it.sizeBytes }
                    SortField.TYPE -> compareBy<CloudFile> { it.category }
                }
                if (uiState.sortDirection == SortDirection.ASC) base.sortedWith(comparator)
                else base.sortedWith(comparator.reversed())
            }

            if (foldersInView.isEmpty() && filesInView.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = KadamTextSecondary,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (q.isBlank()) "This folder is empty" else "No matching files or folders",
                            style = MaterialTheme.typography.titleMedium,
                            color = KadamTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Upload files or create a folder to organize your Kadam Cloud drive.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KadamTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = onUploadClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KadamWhiteAction,
                                    contentColor = KadamOnWhiteAction
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Upload files")
                            }
                            OutlinedButton(
                                onClick = onCreateFolderClick,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("New folder", color = KadamTextPrimary)
                            }
                        }
                    }
                }
            } else if (isGridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(foldersInView, key = { "fg_${it.id}" }) { folder ->
                        val subFolders = uiState.activeFolders.count { it.parentId == folder.id }
                        val filesCount = uiState.activeFiles.count { it.folderId == folder.id }
                        FolderGridCard(
                            folder = folder,
                            subFolderCount = subFolders,
                            fileCount = filesCount,
                            onClick = { onOpenFolder(folder.id) },
                            onMoreClick = { onFolderMoreClick(folder) }
                        )
                    }
                    items(filesInView, key = { "flg_${it.id}" }) { file ->
                        FileGridCard(
                            file = file,
                            signedUrl = uiState.signedUrls[file.id],
                            onClick = { onFileClick(file) },
                            onMoreClick = { onFileMoreClick(file) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(foldersInView, key = { "f_${it.id}" }) { folder ->
                        val subFolders = uiState.activeFolders.count { it.parentId == folder.id }
                        val filesCount = uiState.activeFiles.count { it.folderId == folder.id }
                        FolderListRow(
                            folder = folder,
                            subFolderCount = subFolders,
                            fileCount = filesCount,
                            onClick = { onOpenFolder(folder.id) },
                            onMoreClick = { onFolderMoreClick(folder) }
                        )
                    }
                    items(filesInView, key = { "fl_${it.id}" }) { file ->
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
        } else {
            // Syncs Tab (matches screenshot 4)
            SyncsTabContent(
                syncConfigs = uiState.syncConfigs,
                hideSyncBanner = hideSyncBanner,
                onDismissSyncBanner = onDismissSyncBanner,
                onAddSyncClick = onAddSyncClick,
                onRunSyncNow = onRunSyncNow,
                onToggleSync = onToggleSync,
                onDeleteSync = onDeleteSync
            )
        }
    }
}

@Composable
private fun SyncsTabContent(
    syncConfigs: List<SyncConfig>,
    hideSyncBanner: Boolean,
    onDismissSyncBanner: () -> Unit,
    onAddSyncClick: () -> Unit,
    onRunSyncNow: (SyncConfig) -> Unit,
    onToggleSync: (SyncConfig) -> Unit,
    onDeleteSync: (SyncConfig) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (!hideSyncBanner) {
            Surface(
                color = KadamWarningContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismissSyncBanner)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "Background sync notice",
                        tint = KadamWarningAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.sync_banner_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = KadamTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (syncConfigs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sync_devices_1796537399874),
                    contentDescription = "Sync devices illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(176.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = stringResource(R.string.sync_empty_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = KadamTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.sync_empty_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = KadamTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                Button(
                    onClick = onAddSyncClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KadamWhiteAction,
                        contentColor = KadamOnWhiteAction
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_new_sync_button")
                ) {
                    Text(
                        text = stringResource(R.string.add_new_sync),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(36.dp))
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(syncConfigs, key = { it.id }) { sync ->
                    Surface(
                        color = KadamSurfaceCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = "Folder sync",
                                    tint = KadamRed,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${sync.localFolderName} → ${sync.remoteFolderName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KadamTextPrimary
                                    )
                                    val lastText = sync.lastSyncedAt?.let {
                                        "Last synced ${FormatUtils.formatShortDate(it)}"
                                    } ?: "Ready to sync"
                                    Text(
                                        text = lastText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KadamTextSecondary
                                    )
                                }
                                Switch(
                                    checked = sync.enabled,
                                    onCheckedChange = { onToggleSync(sync) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = KadamRed
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onRunSyncNow(sync) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KadamWhiteAction,
                                        contentColor = KadamOnWhiteAction
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Sync now")
                                }
                                IconButton(onClick = { onDeleteSync(sync) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete sync",
                                        tint = KadamTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onAddSyncClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KadamWhiteAction,
                            contentColor = KadamOnWhiteAction
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.add_new_sync), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
