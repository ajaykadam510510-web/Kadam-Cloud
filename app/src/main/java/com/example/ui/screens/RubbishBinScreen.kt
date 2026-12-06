package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.SortDirection
import com.example.data.model.SortField
import com.example.ui.KadamCloudUiState
import com.example.ui.components.FileGridCard
import com.example.ui.components.FileThumbnailOrIcon
import com.example.ui.components.FolderGridCard
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamFolderGold
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamSurfaceCard
import com.example.ui.theme.KadamSurfaceElevated
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary
import com.example.util.FormatUtils

private sealed interface RubbishSheetTarget {
    data class FileTarget(val file: CloudFile) : RubbishSheetTarget
    data class FolderTarget(val folder: CloudFolder, val childCount: Int) : RubbishSheetTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun RubbishBinScreen(
    uiState: KadamCloudUiState,
    isGridMode: Boolean,
    fileLabels: Map<String, String> = emptyMap(),
    onBack: () -> Unit,
    onToggleGridMode: () -> Unit,
    onSortChange: (SortField, SortDirection) -> Unit,
    onEnsureSignedUrl: (CloudFile) -> Unit,
    onRestoreFile: (CloudFile) -> Unit,
    onDeleteFileForever: (CloudFile) -> Unit,
    onRestoreFolder: (CloudFolder) -> Unit,
    onDeleteFolderForever: (CloudFolder) -> Unit,
    onEmptyBin: () -> Unit,
    onOverlayChange: (Boolean) -> Unit = {}
) {
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    var sheetTarget by remember { mutableStateOf<RubbishSheetTarget?>(null) }
    var infoFile by remember { mutableStateOf<CloudFile?>(null) }
    var infoFolder by remember { mutableStateOf<Pair<CloudFolder, Int>?>(null) }
    var confirmDeleteTarget by remember { mutableStateOf<RubbishSheetTarget?>(null) }

    // Multi-selection support on long press
    var selectedFileIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val selectedCount = selectedFileIds.size + selectedFolderIds.size
    val isSelectionMode = selectedCount > 0

    LaunchedEffect(showSearch, isSelectionMode) {
        onOverlayChange(showSearch && !isSelectionMode)
    }

    fun clearSelection() {
        selectedFileIds = emptySet()
        selectedFolderIds = emptySet()
    }

    BackHandler(enabled = isSelectionMode || showSearch) {
        when {
            isSelectionMode -> clearSelection()
            showSearch -> {
                searchQuery = ""
                showSearch = false
            }
        }
    }

    val trashedFolderIds = remember(uiState.trashedFolders) {
        uiState.trashedFolders.map { it.id }.toSet()
    }
    val q = if (showSearch) searchQuery.trim() else ""

    val foldersInView = remember(uiState.trashedFolders, trashedFolderIds, q, uiState.sortDirection) {
        val base = if (q.isBlank()) {
            // Show top-level trashed folders cleanly (their subfolders/files cascade on restore/delete)
            uiState.trashedFolders.filter { it.parentId == null || it.parentId !in trashedFolderIds }
        } else {
            uiState.trashedFolders.filter { it.name.contains(q, ignoreCase = true) }
        }
        if (uiState.sortDirection == SortDirection.ASC) {
            base.sortedBy { it.name.lowercase() }
        } else {
            base.sortedByDescending { it.name.lowercase() }
        }
    }

    val filesInView = remember(uiState.trashedFiles, trashedFolderIds, q, uiState.sortField, uiState.sortDirection) {
        val base = if (q.isBlank()) {
            // Files individually trashed outside a trashed folder appear directly in the list
            uiState.trashedFiles.filter { it.folderId == null || it.folderId !in trashedFolderIds }
        } else {
            uiState.trashedFiles.filter { it.name.contains(q, ignoreCase = true) }
        }
        val comparator = when (uiState.sortField) {
            SortField.NAME -> compareBy<CloudFile> { it.name.lowercase() }
            SortField.DATE -> compareBy<CloudFile> { it.trashedAt ?: it.updatedAt.ifBlank { it.createdAt } }
            SortField.SIZE -> compareBy<CloudFile> { it.sizeBytes }
            SortField.TYPE -> compareBy<CloudFile> { it.category }
        }
        if (uiState.sortDirection == SortDirection.ASC) {
            base.sortedWith(comparator)
        } else {
            base.sortedWith(comparator.reversed())
        }
    }

    val hasAnyTrashedItems = uiState.trashedFiles.isNotEmpty() || uiState.trashedFolders.isNotEmpty()

    if (showSearch && !isSelectionMode) {
        KadamSearchScaffold(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onBack = {
                searchQuery = ""
                showSearch = false
            },
            emptySubtitle = "Search deleted files and folders",
            isEmptyResults = foldersInView.isEmpty() && filesInView.isEmpty(),
            backTestTag = "rubbish_search_back",
            inputTestTag = "rubbish_search_input"
        ) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(foldersInView, key = { "stf_${it.id}" }) { folder ->
                    val subCount = uiState.folders.count { it.parentId == folder.id }
                    val fileCount = uiState.files.count { it.folderId == folder.id }
                    val childCount = subCount + fileCount
                    RubbishFolderRow(
                        folder = folder,
                        childCount = childCount,
                        isSelected = false,
                        isSelectionMode = false,
                        onClick = { sheetTarget = RubbishSheetTarget.FolderTarget(folder, childCount) },
                        onLongClick = {},
                        onMoreClick = { sheetTarget = RubbishSheetTarget.FolderTarget(folder, childCount) }
                    )
                }
                items(filesInView, key = { "stfl_${it.id}" }) { file ->
                    LaunchedEffect(file.id) {
                        if ((file.category == "image" || file.category == "video") &&
                            uiState.signedUrls[file.id].isNullOrBlank()
                        ) {
                            onEnsureSignedUrl(file)
                        }
                    }
                    RubbishFileRow(
                        file = file,
                        signedUrl = uiState.signedUrls[file.id],
                        isSelected = false,
                        isSelectionMode = false,
                        onClick = { sheetTarget = RubbishSheetTarget.FileTarget(file) },
                        onLongClick = {},
                        onMoreClick = { sheetTarget = RubbishSheetTarget.FileTarget(file) }
                    )
                }
            }
        }
    } else {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        // Top App Bar (Selection Mode vs Normal Rubbish Bin Top Bar)
        if (isSelectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { clearSelection() },
                    modifier = Modifier.testTag("rubbish_selection_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close selection",
                        tint = KadamTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$selectedCount",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = KadamTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val filesToRestore = uiState.trashedFiles.filter { it.id in selectedFileIds }
                        val foldersToRestore = uiState.trashedFolders.filter { it.id in selectedFolderIds }
                        clearSelection()
                        foldersToRestore.forEach(onRestoreFolder)
                        filesToRestore.forEach(onRestoreFile)
                    },
                    modifier = Modifier.testTag("rubbish_selection_restore")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = "Restore selected",
                        tint = KadamTextPrimary
                    )
                }
                IconButton(
                    onClick = {
                        val filesToDelete = uiState.trashedFiles.filter { it.id in selectedFileIds }
                        val foldersToDelete = uiState.trashedFolders.filter { it.id in selectedFolderIds }
                        clearSelection()
                        filesToDelete.forEach(onDeleteFileForever)
                        foldersToDelete.forEach(onDeleteFolderForever)
                    },
                    modifier = Modifier.testTag("rubbish_selection_delete")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Delete permanently",
                        tint = KadamRed
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 4.dp, top = 10.dp, bottom = 4.dp),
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
                    text = "Rubbish bin",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp
                    ),
                    color = KadamTextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = {
                        searchQuery = ""
                        showSearch = true
                    },
                    modifier = Modifier.testTag("rubbish_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search Rubbish bin",
                        tint = KadamTextPrimary
                    )
                }
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("rubbish_overflow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Rubbish bin options",
                            tint = KadamTextPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        containerColor = KadamSurfaceElevated,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Empty Rubbish bin",
                                    color = if (hasAnyTrashedItems) KadamTextPrimary else KadamTextSecondary,
                                    fontSize = 15.sp
                                )
                            },
                            enabled = hasAnyTrashedItems,
                            onClick = {
                                showOverflowMenu = false
                                showEmptyConfirm = true
                            },
                            modifier = Modifier.testTag("empty_bin_button")
                        )
                    }
                }
            }
        }

        // Sort ("Name ↑") & Grid/List toggle bar (matching Screenshot 3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box {
                val sortLabel = when (uiState.sortField) {
                    SortField.NAME -> "Name"
                    SortField.DATE -> "Date"
                    SortField.SIZE -> "Size"
                    SortField.TYPE -> "Type"
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showSortMenu = true }
                        .padding(vertical = 8.dp, horizontal = 2.dp)
                        .testTag("rubbish_sort_selector")
                ) {
                    Text(
                        text = sortLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = KadamTextSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            val nextDir = if (uiState.sortDirection == SortDirection.ASC) {
                                SortDirection.DESC
                            } else {
                                SortDirection.ASC
                            }
                            onSortChange(uiState.sortField, nextDir)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.sortDirection == SortDirection.ASC) {
                                Icons.Filled.ArrowUpward
                            } else {
                                Icons.Filled.ArrowDownward
                            },
                            contentDescription = "Toggle sort order",
                            tint = KadamTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = KadamSurfaceElevated
                ) {
                    SortField.entries.forEach { field ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Sort by ${field.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                    color = KadamTextPrimary
                                )
                            },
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
                modifier = Modifier.testTag("rubbish_view_toggle")
            ) {
                Icon(
                    imageVector = if (isGridMode) {
                        Icons.AutoMirrored.Filled.ViewList
                    } else {
                        Icons.Outlined.GridView
                    },
                    contentDescription = if (isGridMode) "Switch to list view" else "Switch to grid view",
                    tint = KadamTextSecondary
                )
            }
        }

        // Empty State vs List / Grid
        if (foldersInView.isEmpty() && filesInView.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = KadamTextSecondary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (q.isBlank()) "Rubbish bin is empty" else "No matching items in Rubbish bin",
                        style = MaterialTheme.typography.titleMedium,
                        color = KadamTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (q.isBlank()) {
                            "Deleted photos, videos, files and folders will appear here."
                        } else {
                            "Try another filename."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = KadamTextSecondary
                    )
                }
            }
        } else if (isGridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(foldersInView, key = { "tf_${it.id}" }) { folder ->
                    val subCount = uiState.folders.count { it.parentId == folder.id }
                    val fileCount = uiState.files.count { it.folderId == folder.id }
                    FolderGridCard(
                        folder = folder,
                        subFolderCount = subCount,
                        fileCount = fileCount,
                        onClick = {
                            sheetTarget = RubbishSheetTarget.FolderTarget(folder, subCount + fileCount)
                        },
                        onMoreClick = {
                            sheetTarget = RubbishSheetTarget.FolderTarget(folder, subCount + fileCount)
                        }
                    )
                }
                items(filesInView, key = { "tfl_${it.id}" }) { file ->
                    LaunchedEffect(file.id) {
                        if ((file.category == "image" || file.category == "video") &&
                            uiState.signedUrls[file.id].isNullOrBlank()
                        ) {
                            onEnsureSignedUrl(file)
                        }
                    }
                    FileGridCard(
                        file = file,
                        signedUrl = uiState.signedUrls[file.id],
                        onClick = { sheetTarget = RubbishSheetTarget.FileTarget(file) },
                        onMoreClick = { sheetTarget = RubbishSheetTarget.FileTarget(file) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(foldersInView, key = { "tf_${it.id}" }) { folder ->
                    val subCount = uiState.folders.count { it.parentId == folder.id }
                    val fileCount = uiState.files.count { it.folderId == folder.id }
                    val childCount = subCount + fileCount
                    val isSelected = folder.id in selectedFolderIds
                    RubbishFolderRow(
                        folder = folder,
                        childCount = childCount,
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        onClick = {
                            if (isSelectionMode) {
                                selectedFolderIds = if (isSelected) {
                                    selectedFolderIds - folder.id
                                } else {
                                    selectedFolderIds + folder.id
                                }
                            } else {
                                sheetTarget = RubbishSheetTarget.FolderTarget(folder, childCount)
                            }
                        },
                        onLongClick = {
                            selectedFolderIds = if (isSelected) {
                                selectedFolderIds - folder.id
                            } else {
                                selectedFolderIds + folder.id
                            }
                        },
                        onMoreClick = {
                            sheetTarget = RubbishSheetTarget.FolderTarget(folder, childCount)
                        }
                    )
                }

                items(filesInView, key = { "tfl_${it.id}" }) { file ->
                    LaunchedEffect(file.id) {
                        if ((file.category == "image" || file.category == "video") &&
                            uiState.signedUrls[file.id].isNullOrBlank()
                        ) {
                            onEnsureSignedUrl(file)
                        }
                    }
                    val isSelected = file.id in selectedFileIds
                    RubbishFileRow(
                        file = file,
                        signedUrl = uiState.signedUrls[file.id],
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        onClick = {
                            if (isSelectionMode) {
                                selectedFileIds = if (isSelected) {
                                    selectedFileIds - file.id
                                } else {
                                    selectedFileIds + file.id
                                }
                            } else {
                                sheetTarget = RubbishSheetTarget.FileTarget(file)
                            }
                        },
                        onLongClick = {
                            selectedFileIds = if (isSelected) {
                                selectedFileIds - file.id
                            } else {
                                selectedFileIds + file.id
                            }
                        },
                        onMoreClick = { sheetTarget = RubbishSheetTarget.FileTarget(file) }
                    )
                }
            }
        }
    }
    }

    // Bottom Sheet matching Screenshot 2 (Header thumbnail + name + size·date, Info, Restore, Delete permanently)
    sheetTarget?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { sheetTarget = null },
            containerColor = KadamSurfaceCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 18.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (target) {
                        is RubbishSheetTarget.FileTarget -> {
                            FileThumbnailOrIcon(
                                file = target.file,
                                signedUrl = uiState.signedUrls[target.file.id],
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.file.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    ),
                                    color = KadamTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = buildFileMetaLine(target.file),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = KadamTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        is RubbishSheetTarget.FolderTarget -> {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = KadamFolderGold,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.folder.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    ),
                                    color = KadamTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val dateTime = formatRubbishDateTime(
                                    target.folder.trashedAt ?: target.folder.updatedAt.ifBlank { target.folder.createdAt }
                                )
                                val subtitle = buildString {
                                    append("${target.childCount} ${if (target.childCount == 1) "item" else "items"}")
                                    if (dateTime.isNotBlank()) append(" · $dateTime")
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = KadamTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Info
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val current = target
                            sheetTarget = null
                            when (current) {
                                is RubbishSheetTarget.FileTarget -> infoFile = current.file
                                is RubbishSheetTarget.FolderTarget -> infoFolder = current.folder to current.childCount
                            }
                        }
                        .padding(horizontal = 22.dp, vertical = 15.dp)
                        .testTag("rubbish_sheet_info"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info",
                        tint = KadamTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(22.dp))
                    Text(
                        text = "Info",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = KadamTextPrimary
                    )
                }

                // Restore
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val current = target
                            sheetTarget = null
                            when (current) {
                                is RubbishSheetTarget.FileTarget -> onRestoreFile(current.file)
                                is RubbishSheetTarget.FolderTarget -> onRestoreFolder(current.folder)
                            }
                        }
                        .padding(horizontal = 22.dp, vertical = 15.dp)
                        .testTag("rubbish_sheet_restore"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = "Restore",
                        tint = KadamTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(22.dp))
                    Text(
                        text = "Restore",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = KadamTextPrimary
                    )
                }

                // Delete permanently
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val current = target
                            sheetTarget = null
                            confirmDeleteTarget = current
                        }
                        .padding(horizontal = 22.dp, vertical = 15.dp)
                        .testTag("rubbish_sheet_delete_permanently"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Delete permanently",
                        tint = KadamRed,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(22.dp))
                    Text(
                        text = "Delete permanently",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = KadamRed
                    )
                }
            }
        }
    }

    // File Info Modal
    infoFile?.let { file ->
        val folderName = file.folderId?.let { id ->
            uiState.folders.firstOrNull { it.id == id }?.name
        }
        FileInfoModal(
            file = file,
            folderName = folderName,
            label = fileLabels[file.id],
            onDismiss = { infoFile = null }
        )
    }

    // Folder Info Modal
    infoFolder?.let { (folder, childCount) ->
        AlertDialog(
            onDismissRequest = { infoFolder = null },
            containerColor = KadamSurfaceCard,
            title = { Text("Folder info", color = KadamTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Name: ${folder.name}", color = KadamTextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Text("Items inside: $childCount", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                    val created = FormatUtils.formatDateTime(folder.createdAt)
                    if (created.isNotBlank()) {
                        Text("Created: $created", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    val trashed = FormatUtils.formatDateTime(folder.trashedAt)
                    if (trashed.isNotBlank()) {
                        Text("Moved to bin: $trashed", color = KadamTextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoFolder = null }) {
                    Text("Close", color = KadamRed)
                }
            }
        )
    }

    // Single Item Permanent Delete Confirmation
    confirmDeleteTarget?.let { target ->
        val itemName = when (target) {
            is RubbishSheetTarget.FileTarget -> target.file.name
            is RubbishSheetTarget.FolderTarget -> target.folder.name
        }
        AlertDialog(
            onDismissRequest = { confirmDeleteTarget = null },
            containerColor = KadamSurfaceCard,
            title = { Text("Delete permanently?", color = KadamTextPrimary) },
            text = {
                Text(
                    text = "\"$itemName\" will be permanently deleted from Kadam Cloud and Supabase Storage. This cannot be undone.",
                    color = KadamTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteTarget = null
                        when (target) {
                            is RubbishSheetTarget.FileTarget -> onDeleteFileForever(target.file)
                            is RubbishSheetTarget.FolderTarget -> onDeleteFolderForever(target.folder)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_permanently_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTarget = null }) {
                    Text("Cancel", color = KadamTextSecondary)
                }
            }
        )
    }

    // Empty Rubbish Bin Confirmation
    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            containerColor = KadamSurfaceCard,
            title = { Text("Empty Rubbish bin?", color = KadamTextPrimary) },
            text = {
                Text(
                    text = "All items in the Rubbish bin will be permanently deleted from Kadam Cloud and Supabase Storage. This cannot be undone.",
                    color = KadamTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEmptyConfirm = false
                        onEmptyBin()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KadamRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_empty_bin_button")
                ) {
                    Text("Empty bin")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) {
                    Text("Cancel", color = KadamTextSecondary)
                }
            }
        )
    }
}

private fun formatRubbishDateTime(iso: String?): String {
    return FormatUtils.formatDateTime(iso).ifBlank { FormatUtils.formatShortDate(iso) }
}

private fun buildFileMetaLine(file: CloudFile): String {
    val sizeText = FormatUtils.formatBytes(file.sizeBytes)
    val dateTime = formatRubbishDateTime(file.trashedAt ?: file.updatedAt.ifBlank { file.createdAt })
    return if (dateTime.isNotBlank()) "$sizeText · $dateTime" else sizeText
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RubbishFolderRow(
    folder: CloudFolder,
    childCount: Int,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val dateTime = formatRubbishDateTime(folder.trashedAt ?: folder.updatedAt.ifBlank { folder.createdAt })
    val subtitle = buildString {
        append("$childCount ${if (childCount == 1) "item" else "items"}")
        if (dateTime.isNotBlank()) append(" · $dateTime")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) KadamRed.copy(alpha = 0.12f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
            .testTag("rubbish_folder_row_${folder.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Folder,
                contentDescription = "Folder",
                tint = KadamFolderGold,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                color = KadamTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = KadamTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelectionMode) {
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = if (isSelected) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Outlined.RadioButtonUnchecked
                    },
                    contentDescription = if (isSelected) "Selected" else "Select",
                    tint = if (isSelected) KadamRed else KadamTextSecondary
                )
            }
        } else {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("rubbish_more_folder_${folder.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Folder options",
                    tint = KadamTextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RubbishFileRow(
    file: CloudFile,
    signedUrl: String?,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val metaLine = buildFileMetaLine(file)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) KadamRed.copy(alpha = 0.12f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
            .testTag("rubbish_file_row_${file.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumbnailOrIcon(
            file = file,
            signedUrl = signedUrl,
            size = 44.dp
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                color = KadamTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = metaLine,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = KadamTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelectionMode) {
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = if (isSelected) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Outlined.RadioButtonUnchecked
                    },
                    contentDescription = if (isSelected) "Selected" else "Select",
                    tint = if (isSelected) KadamRed else KadamTextSecondary
                )
            }
        } else {
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("rubbish_more_file_${file.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "File options",
                    tint = KadamTextSecondary
                )
            }
        }
    }
}
