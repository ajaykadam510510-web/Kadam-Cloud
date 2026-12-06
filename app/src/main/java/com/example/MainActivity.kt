package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.SharedLink
import com.example.ui.AuthUiState
import com.example.ui.KadamCloudViewModel
import com.example.ui.screens.AddToAlbumModal
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateAndUploadSheet
import com.example.ui.screens.DriveScreen
import com.example.ui.screens.FileActionSheet
import com.example.ui.screens.FileInfoModal
import com.example.ui.screens.FolderActionSheet
import com.example.ui.screens.FullScreenFileViewerDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaScreen
import com.example.ui.screens.MenuDestination
import com.example.ui.screens.MenuDetailHost
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MoveToFolderModal
import com.example.ui.screens.ShareLinkResultModal
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TextInputModal
import com.example.ui.theme.KadamBackground
import com.example.ui.theme.KadamBottomBarBg
import com.example.ui.theme.KadamCloudTheme
import com.example.ui.theme.KadamDivider
import com.example.ui.theme.KadamOnWhiteAction
import com.example.ui.theme.KadamRed
import com.example.ui.theme.KadamTextSecondary
import com.example.ui.theme.KadamWhiteAction
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KadamCloudTheme {
                KadamCloudRoot()
            }
        }
    }
}

@Composable
fun KadamCloudRoot(vm: KadamCloudViewModel = viewModel()) {
    val authState by vm.authState.collectAsStateWithLifecycle()
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    when (authState) {
        AuthUiState.Loading -> SplashScreen()
        AuthUiState.Unauthenticated -> AuthScreen(
            isSupabaseConfigured = vm.isSupabaseConfigured,
            isBusy = uiState.isAuthBusy,
            errorMessage = uiState.authError,
            noticeMessage = uiState.authNotice,
            onClearMessages = vm::clearAuthMessages,
            onSignIn = vm::signIn,
            onSignUp = vm::signUp
        )
        is AuthUiState.Authenticated -> KadamCloudMainShell(vm = vm)
    }
}

@Composable
private fun KadamCloudMainShell(vm: KadamCloudViewModel) {
    val context = LocalContext.current
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val transfers by vm.transfers.collectAsStateWithLifecycle()
    val cameraUploadsEnabled by vm.cameraUploadsEnabled.collectAsStateWithLifecycle()
    val hideCameraBanner by vm.hideCameraBanner.collectAsStateWithLifecycle()
    val hideSyncBanner by vm.hideSyncBanner.collectAsStateWithLifecycle()
    val isGridMode by vm.isGridMode.collectAsStateWithLifecycle()

    var bottomTab by remember { mutableIntStateOf(0) } // 0: Home, 1: Drive, 2: Media, 3: Menu
    var driveSubTab by remember { mutableIntStateOf(0) } // 0: Cloud drive, 1: Syncs
    var activeMenuDestination by remember { mutableStateOf<MenuDestination?>(null) }

    var showCreateSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var selectedFileForSheet by remember { mutableStateOf<CloudFile?>(null) }
    var selectedFolderForSheet by remember { mutableStateOf<CloudFolder?>(null) }
    var renameTargetFile by remember { mutableStateOf<CloudFile?>(null) }
    var renameTargetFolder by remember { mutableStateOf<CloudFolder?>(null) }
    var moveTargetFile by remember { mutableStateOf<CloudFile?>(null) }
    var addToAlbumFile by remember { mutableStateOf<CloudFile?>(null) }
    var infoTargetFile by remember { mutableStateOf<CloudFile?>(null) }
    var generatedShareLink by remember { mutableStateOf<SharedLink?>(null) }

    var pendingScanUri by remember { mutableStateOf<Uri?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeSnackbar()
        }
    }

    // Launchers
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.uploadUris(uris)
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.uploadUris(uris)
        }
    }

    val cameraScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingScanUri
        if (success && uri != null) {
            vm.uploadCameraScan(uri)
        }
        pendingScanUri = null
    }

    val syncFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            var localName = "Device folder"
            if (treeDocId != null) {
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
                context.contentResolver.query(
                    docUri,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst() && c.columnCount > 0) {
                        localName = c.getString(0) ?: localName
                    }
                }
            }
            val currentCloudFolder = uiState.activeFolders.firstOrNull { it.id == uiState.currentFolderId }
            vm.addSyncConfig(treeUri.toString(), localName, currentCloudFolder)
        }
    }

    fun launchDocScanner() {
        val tempFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        pendingScanUri = uri
        cameraScanLauncher.launch(uri)
    }

    if (activeMenuDestination == null && bottomTab != 0) {
        BackHandler {
            bottomTab = 0
        }
    }

    val storageBreakdown = remember(uiState.files, uiState.profile) { vm.storageBreakdown() }
    val activeTransfersCount = transfers.count {
        it.status.name == "IN_PROGRESS" || it.status.name == "QUEUED"
    }

    if (activeMenuDestination != null) {
        MenuDetailHost(
            destination = activeMenuDestination!!,
            uiState = uiState,
            storageBreakdown = storageBreakdown,
            transfers = transfers,
            cameraUploadsEnabled = cameraUploadsEnabled,
            isGridMode = isGridMode,
            offlineBytesUsed = vm.repository.offlineFileManager.totalOfflineBytes(),
            onBack = { activeMenuDestination = null },
            onUpdateName = vm::updateDisplayName,
            onFileClick = vm::openPreview,
            onFileMoreClick = { selectedFileForSheet = it },
            onFolderClick = { folder ->
                activeMenuDestination = null
                bottomTab = 1
                driveSubTab = 0
                vm.openFolder(folder.id)
            },
            onFolderMoreClick = { selectedFolderForSheet = it },
            onAddContact = vm::addContact,
            onDeleteContact = vm::deleteContact,
            onRevokeLink = vm::revokeShareLink,
            onRetryTransfer = vm::retryTransfer,
            onCancelTransfer = vm::cancelTransfer,
            onClearTransfers = vm::clearCompletedTransfers,
            onRemoveOffline = vm::removeOffline,
            onRestoreFile = vm::restoreFile,
            onDeleteFileForever = vm::deleteFileForever,
            onRestoreFolder = vm::restoreFolder,
            onDeleteFolderForever = vm::deleteFolderForever,
            onEmptyBin = vm::emptyRubbishBin,
            onToggleCameraUploads = vm::enableCameraUploads,
            onToggleGridMode = vm::toggleGridMode,
            onClearCache = vm::clearPreviewCache,
            onShowMessage = vm::showMessage
        )
    } else {
        Scaffold(
            containerColor = KadamBackground,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (bottomTab == 0 || (bottomTab == 1 && driveSubTab == 0)) {
                    FloatingActionButton(
                        onClick = { showCreateSheet = true },
                        containerColor = KadamWhiteAction,
                        contentColor = KadamOnWhiteAction,
                        shape = RoundedCornerShape(16.dp),
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("main_fab_add")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Upload or create",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(KadamBottomBarBg)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    HorizontalDivider(color = KadamDivider, thickness = 0.8.dp)
                    NavigationBar(
                        containerColor = KadamBottomBarBg,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.height(64.dp)
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = KadamRed,
                            selectedTextColor = KadamRed,
                            unselectedIconColor = KadamTextSecondary,
                            unselectedTextColor = KadamTextSecondary,
                            indicatorColor = Color.Transparent
                        )
                        NavigationBarItem(
                            selected = bottomTab == 0,
                            onClick = { bottomTab = 0 },
                            icon = {
                                Icon(
                                    imageVector = if (bottomTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = stringResource(R.string.nav_home)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(R.string.nav_home),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (bottomTab == 0) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_home")
                        )
                        NavigationBarItem(
                            selected = bottomTab == 1,
                            onClick = { bottomTab = 1 },
                            icon = {
                                Icon(
                                    imageVector = if (bottomTab == 1) Icons.Filled.Folder else Icons.Outlined.Folder,
                                    contentDescription = stringResource(R.string.nav_drive)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(R.string.nav_drive),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (bottomTab == 1) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_drive")
                        )
                        NavigationBarItem(
                            selected = bottomTab == 2,
                            onClick = { bottomTab = 2 },
                            icon = {
                                Icon(
                                    imageVector = if (bottomTab == 2) Icons.Filled.Image else Icons.Outlined.Image,
                                    contentDescription = stringResource(R.string.nav_media)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(R.string.nav_media),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (bottomTab == 2) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_media")
                        )
                        NavigationBarItem(
                            selected = bottomTab == 3,
                            onClick = { bottomTab = 3 },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.nav_menu)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(R.string.nav_menu),
                                    fontSize = 11.5.sp,
                                    fontWeight = if (bottomTab == 3) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_menu")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (bottomTab) {
                    0 -> HomeScreen(
                        uiState = uiState,
                        transfers = transfers,
                        usedBytes = storageBreakdown.totalUsedBytes,
                        onSearchQueryChange = vm::setSearchQuery,
                        onQuickFilterClick = vm::setHomeQuickFilter,
                        onOpenSharedItems = { activeMenuDestination = MenuDestination.SHARED_ITEMS },
                        onOpenStorage = { activeMenuDestination = MenuDestination.STORAGE },
                        onUploadClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        onFileClick = vm::openPreview,
                        onFileMoreClick = { selectedFileForSheet = it },
                        onOpenTransfers = { activeMenuDestination = MenuDestination.TRANSFERS },
                        onRetryTransfer = vm::retryTransfer,
                        onCameraUploadsClick = {
                            vm.enableCameraUploads(true)
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onAddSyncClick = {
                            bottomTab = 1
                            driveSubTab = 1
                        },
                        onScanDocClick = { launchDocScanner() },
                        onCreateAlbumClick = { showCreateAlbumDialog = true },
                        onRefresh = vm::refreshAll
                    )
                    1 -> DriveScreen(
                        selectedTab = driveSubTab,
                        onTabChange = { driveSubTab = it },
                        uiState = uiState,
                        isGridMode = isGridMode,
                        hideSyncBanner = hideSyncBanner,
                        breadcrumbs = vm.folderBreadcrumbs(),
                        onNavigateUp = vm::navigateUpFolder,
                        onOpenFolder = vm::openFolder,
                        onFolderMoreClick = { selectedFolderForSheet = it },
                        onFileClick = vm::openPreview,
                        onFileMoreClick = { selectedFileForSheet = it },
                        onToggleGridMode = vm::toggleGridMode,
                        onSortChange = vm::setSort,
                        onToggleSortDirection = vm::toggleSortDirection,
                        onSearchQueryChange = vm::setSearchQuery,
                        onCreateFolderClick = { showCreateFolderDialog = true },
                        onUploadClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        onDismissSyncBanner = vm::dismissSyncBanner,
                        onAddSyncClick = { syncFolderPickerLauncher.launch(null) },
                        onRunSyncNow = vm::runSyncNow,
                        onToggleSync = vm::toggleSync,
                        onDeleteSync = vm::deleteSync,
                        onOpenSettings = { activeMenuDestination = MenuDestination.SETTINGS }
                    )
                    2 -> MediaScreen(
                        uiState = uiState,
                        cameraUploadsEnabled = cameraUploadsEnabled,
                        hideCameraBanner = hideCameraBanner,
                        onEnableCameraUploads = {
                            vm.enableCameraUploads(true)
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onDismissCameraBanner = vm::dismissCameraBanner,
                        onPickMediaToUpload = {
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onGroupingChange = vm::setMediaGrouping,
                        onEnsureSignedUrl = vm::ensureSignedUrl,
                        onFileClick = vm::openPreview,
                        onFileMoreClick = { selectedFileForSheet = it },
                        onCreateAlbum = { name, kind -> vm.createAlbum(name, kind) }
                    )
                    3 -> MenuScreen(
                        uiState = uiState,
                        storageBreakdown = storageBreakdown,
                        activeTransfersCount = activeTransfersCount,
                        onNavigate = { activeMenuDestination = it },
                        onScanDocClick = { launchDocScanner() },
                        onLogOut = vm::signOut
                    )
                }
            }
        }
    }

    // Bottom Sheets & Dialogs
    if (showCreateSheet) {
        CreateAndUploadSheet(
            onDismiss = { showCreateSheet = false },
            onUploadFiles = { filePickerLauncher.launch(arrayOf("*/*")) },
            onUploadMedia = {
                mediaPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onScanDoc = { launchDocScanner() },
            onCreateFolder = { showCreateFolderDialog = true }
        )
    }

    if (showCreateFolderDialog) {
        TextInputModal(
            title = "New folder",
            placeholder = "Folder name",
            confirmLabel = "Create",
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name ->
                showCreateFolderDialog = false
                vm.createFolder(name)
            }
        )
    }

    if (showCreateAlbumDialog) {
        TextInputModal(
            title = "New album",
            placeholder = "Album name",
            confirmLabel = "Create",
            onDismiss = { showCreateAlbumDialog = false },
            onConfirm = { name ->
                showCreateAlbumDialog = false
                vm.createAlbum(name, "album")
                bottomTab = 2
            }
        )
    }

    selectedFileForSheet?.let { file ->
        FileActionSheet(
            file = file,
            hasAlbums = uiState.albums.isNotEmpty(),
            onDismiss = { selectedFileForSheet = null },
            onOpen = { vm.openPreview(file) },
            onDownloadOffline = { vm.downloadOffline(file) },
            onShare = { vm.shareFile(file) { generatedShareLink = it } },
            onToggleFavourite = { vm.toggleFileFavourite(file) },
            onAddToAlbum = { addToAlbumFile = file },
            onRename = { renameTargetFile = file },
            onMove = { moveTargetFile = file },
            onTrash = { vm.trashFile(file) },
            onInfo = { infoTargetFile = file }
        )
    }

    selectedFolderForSheet?.let { folder ->
        FolderActionSheet(
            folder = folder,
            onDismiss = { selectedFolderForSheet = null },
            onOpen = {
                bottomTab = 1
                driveSubTab = 0
                vm.openFolder(folder.id)
            },
            onToggleFavourite = { vm.toggleFolderFavourite(folder) },
            onRename = { renameTargetFolder = folder },
            onTrash = { vm.trashFolder(folder) }
        )
    }

    renameTargetFile?.let { file ->
        TextInputModal(
            title = "Rename file",
            initialValue = file.name,
            placeholder = "File name",
            confirmLabel = "Rename",
            onDismiss = { renameTargetFile = null },
            onConfirm = { newName ->
                renameTargetFile = null
                vm.renameFile(file, newName)
            }
        )
    }

    renameTargetFolder?.let { folder ->
        TextInputModal(
            title = "Rename folder",
            initialValue = folder.name,
            placeholder = "Folder name",
            confirmLabel = "Rename",
            onDismiss = { renameTargetFolder = null },
            onConfirm = { newName ->
                renameTargetFolder = null
                vm.renameFolder(folder, newName)
            }
        )
    }

    moveTargetFile?.let { file ->
        MoveToFolderModal(
            folders = uiState.activeFolders,
            onDismiss = { moveTargetFile = null },
            onSelectFolder = { targetId ->
                moveTargetFile = null
                vm.moveFile(file, targetId)
            }
        )
    }

    addToAlbumFile?.let { file ->
        AddToAlbumModal(
            albums = uiState.albums,
            onDismiss = { addToAlbumFile = null },
            onSelectAlbum = { album ->
                addToAlbumFile = null
                vm.addFileToAlbum(album.id, file.id)
            }
        )
    }

    infoTargetFile?.let { file ->
        FileInfoModal(file = file, onDismiss = { infoTargetFile = null })
    }

    generatedShareLink?.let { link ->
        ShareLinkResultModal(
            link = link,
            onDismiss = { generatedShareLink = null },
            onCopied = { vm.showMessage("Signed link copied to clipboard") }
        )
    }

    uiState.previewFile?.let { previewFile ->
        FullScreenFileViewerDialog(
            file = previewFile,
            signedUrl = uiState.previewSignedUrl,
            localFile = uiState.previewLocalFile,
            onDismiss = vm::closePreview,
            onToggleFavourite = { vm.toggleFileFavourite(previewFile) },
            onDownloadOffline = { vm.downloadOffline(previewFile) },
            onShare = { vm.shareFile(previewFile) { generatedShareLink = it } },
            onOpenExternal = { local, signed ->
                val uri = when {
                    local != null && local.exists() -> vm.repository.offlineFileManager.getContentUri(local)
                    !signed.isNullOrBlank() -> Uri.parse(signed)
                    else -> null
                }
                if (uri != null) {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, previewFile.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, "Open ${previewFile.name}"))
                    }.onFailure {
                        vm.showMessage("No app installed to open this file type")
                    }
                }
            }
        )
    }
}
