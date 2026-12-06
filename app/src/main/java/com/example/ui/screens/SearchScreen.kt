package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.ui.components.FileListRow
import com.example.ui.components.FolderListRow
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamTextPrimary
import com.example.ui.theme.KadamTextSecondary

@Composable
fun KadamSearchScaffold(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    emptySubtitle: String,
    isEmptyResults: Boolean,
    placeholderText: String = "Search...",
    backTestTag: String = "search_back_button",
    inputTestTag: String = "search_input",
    autoFocus: Boolean = true,
    resultsContent: @Composable () -> Unit
) {
    BackHandler(onBack = onBack)

    val trimmed = remember(query) { query.trim() }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag(backTestTag)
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
                        text = placeholderText,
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
                    .focusRequester(focusRequester)
                    .testTag(inputTestTag)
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
                    KadamSearchEmptyMagnifierArt()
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
                        text = emptySubtitle,
                        fontSize = 14.5.sp,
                        color = KadamTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (isEmptyResults) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KadamSearchEmptyMagnifierArt()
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
            resultsContent()
        }
    }
}

@Composable
fun CloudDriveSearchFullScreen(
    query: String,
    folders: List<CloudFolder>,
    files: List<CloudFile>,
    signedUrls: Map<String, String>,
    fileLabels: Map<String, String> = emptyMap(),
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onEnsureSignedUrl: (CloudFile) -> Unit,
    onFolderClick: (CloudFolder) -> Unit,
    onFolderMoreClick: (CloudFolder) -> Unit,
    onFileClick: (CloudFile) -> Unit,
    onFileMoreClick: (CloudFile) -> Unit
) {
    val trimmed = remember(query) { query.trim() }
    val matchedFolders = remember(folders, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else folders.filter { it.name.contains(trimmed, ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
    }
    val matchedFiles = remember(files, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else files.filter { it.name.contains(trimmed, ignoreCase = true) }
            .sortedByDescending { it.updatedAt.ifBlank { it.createdAt } }
    }

    KadamSearchScaffold(
        query = query,
        onQueryChange = onQueryChange,
        onBack = onBack,
        emptySubtitle = "Search for files and folders",
        isEmptyResults = matchedFolders.isEmpty() && matchedFiles.isEmpty(),
        backTestTag = "cloud_search_back",
        inputTestTag = "cloud_search_input"
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (matchedFolders.isNotEmpty()) {
                item(key = "hdr_folders") {
                    Text(
                        text = "Folders (${matchedFolders.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = KadamTextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                items(matchedFolders, key = { "sfld_${it.id}" }) { folder ->
                    val subCount = folders.count { it.parentId == folder.id }
                    val fileCount = files.count { it.folderId == folder.id }
                    FolderListRow(
                        folder = folder,
                        subFolderCount = subCount,
                        fileCount = fileCount,
                        onClick = { onFolderClick(folder) },
                        onMoreClick = { onFolderMoreClick(folder) }
                    )
                }
            }
            if (matchedFiles.isNotEmpty()) {
                item(key = "hdr_files") {
                    Text(
                        text = "Files (${matchedFiles.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = KadamTextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                items(matchedFiles, key = { "sfile_${it.id}" }) { file ->
                    LaunchedEffect(file.id) {
                        if ((file.category == "image" || file.category == "video") &&
                            signedUrls[file.id].isNullOrBlank()
                        ) {
                            onEnsureSignedUrl(file)
                        }
                    }
                    FileListRow(
                        file = file,
                        signedUrl = signedUrls[file.id],
                        label = fileLabels[file.id],
                        onClick = { onFileClick(file) },
                        onMoreClick = { onFileMoreClick(file) }
                    )
                }
            }
        }
    }
}

@Composable
fun KadamSearchEmptyMagnifierArt() {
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
