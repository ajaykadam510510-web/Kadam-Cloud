package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.SharedLink
import com.example.data.model.TransferStatus
import com.example.data.model.TransferType
import com.example.ui.AuthUiState
import com.example.ui.KadamCloudViewModel
import com.example.ui.screens.AddToAlbumModal
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CloudDriveSearchFullScreen
import com.example.ui.screens.CreateAndUploadSheet
import com.example.ui.screens.DriveScreen
import com.example.ui.screens.FileActionSheet
import com.example.ui.screens.FileInfoModal
import com.example.ui.screens.FolderActionSheet
import com.example.ui.screens.FullScreenFileViewerDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LabelPickerModal
import com.example.ui.screens.MediaScreen
import com.example.ui.screens.MenuDestination
import com.example.ui.screens.MenuDetailHost
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MoveToFolderModal
import com.example.ui.screens.NewChatModal
import com.example.ui.screens.NewTextFileModal
import com.example.ui.screens.OpenLinkModal
import com.example.ui.screens.ProOnlyFeatureModal
import com.example.ui.screens.SendToChatModal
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
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val isAppLocked by vm.isAppLocked.collectAsStateWithLifecycle()

    KadamCloudTheme(themeMode = themeMode) {
        when (authState) {
            AuthUiState.Loading -> SplashScreen()
            AuthUiState.Unauthenticated -> AuthScreen(
                isSupabaseConfigured = vm.isSupabaseConfigured,
                isBusy = uiState.isAuthBusy,
                errorMessage = uiState.authError,
                noticeMessage = uiState.authNotice,
                onClearMessages = vm::clearAuthMessages,
                onSignIn = vm::signIn,
                onSignUp = vm::signUp,
                onSendPasswordReset = vm::sendPasswordReset
            )
            is AuthUiState.Authenticated -> {
                if (isAppLocked) {
                    PasscodeUnlockScreen(onUnlock = vm::unlockWithPin, onSignOut = vm::signOut)
                } else {
                    KadamCloudMainShell(vm = vm)
                }
            }
        }
    }
}

@Composable
private fun PasscodeUnlockScreen(
    onUnlock: (String) -> Boolean,
    onSignOut: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KadamBackground)
            .padding(24.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Column(
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Kadam Cloud Locked",
                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Enter your 4-digit passcode",
                color = KadamTextSecondary
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(20.dp))
            androidx.compose.material3.OutlinedTextField(
                value = pin,
                onValueChange = {
                    if (it.length <= 4 && it.all(Char::isDigit)) {
                        pin = it
                        error = false
                        if (it.length == 4) {
                            if (!onUnlock(it)) {
                                error = true
                                pin = ""
                            }
                        }
                    }
                },
                label = { Text("Passcode") },
                singleLine = true,
                isError = error,
                supportingText = if (error) { { Text("Incorrect passcode", color = KadamRed) } } else null,
                modifier = Modifier.fillMaxWidth(0.6f)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
            androidx.compose.material3.TextButton(onClick = onSignOut) {
                Text("Log out", color = KadamRed)
            }
        }
    }
}

@Composable
private fun KadamCloudMainShell(vm: KadamCloudViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val transfers by vm.transfers.collectAsStateWithLifecycle()
    val cameraUploadsEnabled by vm.cameraUploadsEnabled.collectAsStateWithLifecycle()
    val hideCameraBanner by vm.hideCameraBanner.collectAsStateWithLifecycle()
    val hideSyncBanner by vm.hideSyncBanner.collectAsStateWithLifecycle()
    val isGridMode by vm.isGridMode.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val hideRecentActivity by vm.hideRecentActivity.collectAsStateWithLifecycle()
    val gallerySubfolders by vm.gallerySubfolders.collectAsStateWithLifecycle()
    val audioBackground by vm.audioBackground.collectAsStateWithLifecycle()
    val passcodePin by vm.passcodePin.collectAsStateWithLifecycle()
    val cameraUploadSettings by vm.cameraUploadSettings.collectAsStateWithLifecycle()
    val syncBackupSettings by vm.syncBackupSettings.collectAsStateWithLifecycle()
    val debrisCacheBytes by vm.debrisCacheBytes.collectAsStateWithLifecycle()
    val chatSettings by vm.chatSettings.collectAsStateWithLifecycle()
    val lastSessionLabel by vm.lastSessionLabel.collectAsStateWithLifecycle()
    val achievementRewards by vm.achievementRewards.collectAsStateWithLifecycle()
    val chatThreads by vm.chatThreads.collectAsStateWithLifecycle()
    val fileLabels by vm.fileLabels.collectAsStateWithLifecycle()
    val homeCustomization by vm.homeCustomization.collectAsStateWithLifecycle()
    val viewedLinks by vm.viewedLinks.collectAsStateWithLifecycle()

    var bottomTab by remember { mutableIntStateOf(0) } // 0: Home, 1: Drive, 2: Media, 3: Menu
    var driveSubTab by remember { mutableIntStateOf(0) } // 0: Cloud drive, 1: Syncs
    var isMediaSelectionMode by remember { mutableStateOf(false) }
    var isMediaOverlayOpen by remember { mutableStateOf(false) }
    var showCloudSearchScreen by remember { mutableStateOf(false) }
    var cloudSearchQuery by remember { mutableStateOf("") }
    var menuBackStack by remember { mutableStateOf<List<MenuDestination>>(emptyList()) }
    val activeMenuDestination = menuBackStack.lastOrNull()

    fun pushMenuDestination(dest: MenuDestination) {
        menuBackStack = menuBackStack + dest
    }

    fun popMenuDestination() {
        menuBackStack = if (menuBackStack.size <= 1) emptyList() else menuBackStack.dropLast(1)
    }

    var showCreateSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var showNewTextFileDialog by remember { mutableStateOf(false) }
    var showOpenLinkDialog by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var selectedFileForSheet by remember { mutableStateOf<CloudFile?>(null) }
    var selectedFolderForSheet by remember { mutableStateOf<CloudFolder?>(null) }
    var renameTargetFile by remember { mutableStateOf<CloudFile?>(null) }
    var renameTargetFolder by remember { mutableStateOf<CloudFolder?>(null) }
    var moveTargetFiles by remember { mutableStateOf<List<CloudFile>>(emptyList()) }
    var copyTargetFiles by remember { mutableStateOf<List<CloudFile>>(emptyList()) }
    var labelTargetFiles by remember { mutableStateOf<List<CloudFile>>(emptyList()) }
    var sendToChatFiles by remember { mutableStateOf<List<CloudFile>>(emptyList()) }
    var showHideProDialog by remember { mutableStateOf(false) }
    var addToAlbumFiles by remember { mutableStateOf<List<CloudFile>>(emptyList()) }
    var infoTargetFile by remember { mutableStateOf<CloudFile?>(null) }
    var generatedShareLink by remember { mutableStateOf<SharedLink?>(null) }

    fun launchOpenExternal(file: CloudFile, local: File?, signed: String?) {
        val uri = when {
            local != null && local.exists() -> vm.repository.offlineFileManager.getContentUri(local)
            !signed.isNullOrBlank() -> Uri.parse(signed)
            else -> null
        }
        if (uri != null) {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, file.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(intent, "Open ${file.name}"))
            }.onFailure {
                vm.showMessage("No app installed to open this file type")
            }
        }
    }

    fun launchShareLinks(title: String, text: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share $title"))
    }

    fun openWebOrShareLink(rawUrl: String, title: String? = null) {
        val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        val label = title ?: Uri.parse(normalized).host ?: normalized
        vm.recordViewedLink(label, normalized)
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        runCatching {
            context.startActivity(viewIntent)
        }.onFailure {
            vm.showMessage("Link saved to Viewed links")
        }
    }

    var pendingScanUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCaptureIsPhoto by remember { mutableStateOf(false) }
    var pendingTreeTarget by remember { mutableStateOf("sync") } // "sync", "backup", "upload_folder", "camera_local", "camera_secondary"
    var pendingMediaFromCamera by remember { mutableStateOf(false) }

    val dcimInitialUri = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:DCIM"
                )
            }.getOrNull()
        } else {
            null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.checkCameraUploadsOnResume()
                vm.refreshProfile()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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
            if (pendingMediaFromCamera && cameraUploadSettings.enabled) {
                vm.uploadCameraPickedMedia(uris)
            } else {
                vm.uploadUris(uris)
            }
        }
        pendingMediaFromCamera = false
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.uploadProfileAvatar(uri)
        }
    }

    val cameraScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingScanUri
        if (success && uri != null) {
            if (pendingCaptureIsPhoto) {
                vm.uploadUris(listOf(uri))
            } else {
                vm.uploadCameraScan(uri)
            }
        }
        pendingScanUri = null
        pendingCaptureIsPhoto = false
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
            val resolvedPath = if (treeDocId != null && treeDocId.startsWith("primary:")) {
                val rel = treeDocId.removePrefix("primary:").trim('/')
                if (rel.isEmpty()) "/storage/emulated/0/" else "/storage/emulated/0/$rel/"
            } else {
                localName
            }
            when (pendingTreeTarget) {
                "camera_local" -> vm.setCameraLocalFolder(treeUri.toString(), resolvedPath)
                "camera_secondary" -> vm.setCameraSecondaryFolder(treeUri.toString(), resolvedPath)
                "upload_folder" -> vm.uploadFolderTree(treeUri, localName)
                "backup" -> {
                    vm.addNewBackup(treeUri.toString(), localName)
                    bottomTab = 1
                    driveSubTab = 1
                }
                else -> {
                    val currentCloudFolder = uiState.activeFolders.firstOrNull { it.id == uiState.currentFolderId }
                    vm.addSyncConfig(treeUri.toString(), localName, currentCloudFolder)
                    bottomTab = 1
                    driveSubTab = 1
                }
            }
        }
    }

    fun launchDocScanner() {
        pendingCaptureIsPhoto = false
        val tempFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        pendingScanUri = uri
        cameraScanLauncher.launch(uri)
    }

    fun launchCameraCapture() {
        pendingCaptureIsPhoto = true
        val tempFile = File(context.cacheDir, "photo_${System.currentTimeMillis()}.jpg")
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
        LaunchedEffect(activeMenuDestination) {
            if (activeMenuDestination == MenuDestination.PROFILE || activeMenuDestination == MenuDestination.EDIT_PROFILE) {
                vm.refreshProfile()
            }
        }
        var isMenuOverlayOpen by remember(activeMenuDestination) { mutableStateOf(false) }
        val showMenuSubBottomBar = activeMenuDestination in setOf(
            MenuDestination.SHARED_ITEMS,
            MenuDestination.ACHIEVEMENTS,
            MenuDestination.CONTACTS,
            MenuDestination.DEVICE_CENTRE,
            MenuDestination.TRANSFERS,
            MenuDestination.FAVOURITES,
            MenuDestination.CHATS,
            MenuDestination.OFFLINE_FILES,
            MenuDestination.RUBBISH_BIN
        )
        Scaffold(
            containerColor = KadamBackground,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showMenuSubBottomBar && !isMenuOverlayOpen) {
                    KadamBottomNavigationBar(
                        selectedTab = 3,
                        onSelectTab = { tab ->
                            menuBackStack = emptyList()
                            bottomTab = tab
                        }
                    )
                }
            }
        ) { detailPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(detailPadding)
                    .then(if (!showMenuSubBottomBar || isMenuOverlayOpen) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            ) {
                MenuDetailHost(
                    destination = activeMenuDestination,
            uiState = uiState,
            storageBreakdown = storageBreakdown,
            transfers = transfers,
            cameraUploadsEnabled = cameraUploadsEnabled,
            cameraUploadSettings = cameraUploadSettings,
            isGridMode = isGridMode,
            themeMode = themeMode,
            hideRecentActivity = hideRecentActivity,
            gallerySubfolders = gallerySubfolders,
            audioBackground = audioBackground,
            hasPasscodeLock = !passcodePin.isNullOrBlank(),
            offlineBytesUsed = vm.repository.offlineFileManager.totalOfflineBytes(),
            onBack = { popMenuDestination() },
            onUpdateName = vm::updateDisplayName,
            onFileClick = vm::openPreview,
            onFileMoreClick = { selectedFileForSheet = it },
            onFolderClick = { folder ->
                menuBackStack = emptyList()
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
            onSetCameraHowToUpload = vm::setCameraHowToUpload,
            onSetCameraChargingOnly = vm::setCameraChargingOnly,
            onSetCameraFileType = vm::setCameraFileType,
            onSetCameraIncludeLocation = vm::setCameraIncludeLocation,
            onSetCameraVideoQuality = vm::setCameraVideoQuality,
            onSetCameraKeepDeviceNames = vm::setCameraKeepDeviceNames,
            onPickCameraLocalFolder = {
                pendingTreeTarget = "camera_local"
                syncFolderPickerLauncher.launch(dcimInitialUri)
            },
            onSelectCameraRemoteFolder = vm::setCameraRemoteFolder,
            onPickCameraSecondaryFolder = {
                pendingTreeTarget = "camera_secondary"
                syncFolderPickerLauncher.launch(dcimInitialUri)
            },
            onClearCameraSecondaryFolder = { vm.setCameraSecondaryFolder(null, null) },
            cameraUploadPauseReason = remember(cameraUploadSettings) {
                vm.checkCameraPauseReason(cameraUploadSettings)
            },
            activeCameraUploadsCount = transfers.count {
                it.type == TransferType.UPLOAD &&
                    (it.status == TransferStatus.IN_PROGRESS || it.status == TransferStatus.QUEUED)
            },
            onRunCameraBackupNow = vm::runCameraBackupNow,
            onPickCameraMediaToUpload = {
                pendingMediaFromCamera = true
                val mediaType = if (cameraUploadSettings.fileUploadType == "Photos only") {
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                } else {
                    ActivityResultContracts.PickVisualMedia.ImageAndVideo
                }
                mediaPickerLauncher.launch(PickVisualMediaRequest(mediaType))
            },
            onOpenCameraUploadsFromSettings = { pushMenuDestination(MenuDestination.CAMERA_UPLOADS) },
            syncBackupSettings = syncBackupSettings,
            debrisCacheBytes = debrisCacheBytes,
            onRefreshDebrisCacheSize = vm::refreshDebrisCacheSize,
            onSetSyncConnectionType = vm::setSyncConnectionType,
            onSetSyncBatteryUsage = vm::setSyncBatteryUsage,
            onSetSyncPauseOnBatterySaver = vm::setSyncPauseOnBatterySaver,
            onClearDebrisCache = vm::clearDebrisCache,
            chatSettings = chatSettings,
            onOpenChatFromSettings = { pushMenuDestination(MenuDestination.CHAT_SETTINGS) },
            onSetChatNotifications = vm::setChatNotifications,
            onSetChatStatus = vm::setChatStatus,
            onSetChatAutoAway = vm::setChatAutoAway,
            onSetChatAutoAwayDelay = vm::setChatAutoAwayDelay,
            onSetChatStatusPersistence = vm::setChatStatusPersistence,
            onSetChatShowLastSeen = vm::setChatShowLastSeen,
            onSetChatImageQuality = vm::setChatImageQuality,
            onSetChatVideoQuality = vm::setChatVideoQuality,
            onSetChatLinkPreviews = vm::setChatLinkPreviews,
            onToggleGridMode = vm::toggleGridMode,
            onClearCache = vm::clearPreviewCache,
            onSetThemeMode = vm::setThemeMode,
            onOpenSyncsFromSettings = { pushMenuDestination(MenuDestination.SYNC_AND_BACKUP) },
            onOpenTransfersFromSettings = { pushMenuDestination(MenuDestination.TRANSFERS) },
            onOpenStorageFromSettings = { pushMenuDestination(MenuDestination.STORAGE) },
            onSortChange = vm::setSort,
            onSetHideRecentActivity = vm::setHideRecentActivity,
            onSetGallerySubfolders = vm::setGallerySubfolders,
            onSetAudioBackground = vm::setAudioBackground,
            onSetPasscodePin = vm::setPasscodePin,
            onChangePassword = vm::changePassword,
            onDeleteAccount = vm::deleteAccountAndSignOut,
            lastSessionLabel = lastSessionLabel,
            onOpenEditAccount = { pushMenuDestination(MenuDestination.EDIT_PROFILE) },
            onChangeProfileImage = {
                avatarPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onChangeEmailAddress = vm::updateEmailAddress,
            onOpenUpgradeFromAccount = { pushMenuDestination(MenuDestination.UPGRADE) },
            onOpenContactsFromAccount = { pushMenuDestination(MenuDestination.CONTACTS) },
            onOpenAchievementsFromAccount = { pushMenuDestination(MenuDestination.ACHIEVEMENTS) },
            onLogOut = {
                menuBackStack = emptyList()
                vm.signOut()
            },
            achievementRewards = achievementRewards,
            onRecordAchievementInvite = vm::recordAchievementInvite,
            onStartVpnTrial = vm::startVpnTrialReward,
            onStartPassTrial = vm::startPassTrialReward,
            chatThreads = chatThreads,
            onSendChatMessage = vm::sendChatMessage,
            onStartContactChat = vm::startContactChat,
            onClearChatThread = vm::clearChatThread,
            onOpenDriveSyncs = {
                menuBackStack = emptyList()
                bottomTab = 1
                driveSubTab = 1
            },
            homeCustomization = homeCustomization,
            onSetHomeShortcutsVisible = vm::setHomeShortcutsVisible,
            onSetHomeMyAccountVisible = vm::setHomeMyAccountVisible,
            onSetHomeSectionVisible = vm::setHomeSectionVisible,
            onReorderHomeSections = vm::setHomeSectionOrder,
            onResetHomeCustomization = vm::resetHomeCustomization,
            onEnsureSignedUrl = vm::ensureSignedUrl,
            fileLabels = fileLabels,
            onOverlayChange = { isMenuOverlayOpen = it },
            onShowMessage = vm::showMessage
        )
            }
        }
    } else {
        Scaffold(
            containerColor = KadamBackground,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (!showCloudSearchScreen && (bottomTab == 0 || (bottomTab == 1 && driveSubTab == 0))) {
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
                if (!showCloudSearchScreen && !(bottomTab == 2 && (isMediaSelectionMode || isMediaOverlayOpen))) {
                    KadamBottomNavigationBar(
                        selectedTab = bottomTab,
                        onSelectTab = {
                            if (it != 2) {
                                isMediaSelectionMode = false
                                isMediaOverlayOpen = false
                            }
                            bottomTab = it
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (showCloudSearchScreen) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            ) {
                if (showCloudSearchScreen) {
                    CloudDriveSearchFullScreen(
                        query = cloudSearchQuery,
                        folders = uiState.activeFolders,
                        files = uiState.activeFiles,
                        signedUrls = uiState.signedUrls,
                        fileLabels = fileLabels,
                        onQueryChange = { cloudSearchQuery = it },
                        onBack = {
                            cloudSearchQuery = ""
                            showCloudSearchScreen = false
                        },
                        onEnsureSignedUrl = vm::ensureSignedUrl,
                        onFolderClick = { folder ->
                            cloudSearchQuery = ""
                            showCloudSearchScreen = false
                            bottomTab = 1
                            driveSubTab = 0
                            vm.openFolder(folder.id)
                        },
                        onFolderMoreClick = { selectedFolderForSheet = it },
                        onFileClick = vm::openPreview,
                        onFileMoreClick = { selectedFileForSheet = it }
                    )
                } else {
                when (bottomTab) {
                    0 -> HomeScreen(
                        uiState = uiState,
                        transfers = transfers,
                        usedBytes = storageBreakdown.totalUsedBytes,
                        hideRecentActivity = hideRecentActivity,
                        homeCustomization = homeCustomization,
                        viewedLinks = viewedLinks,
                        fileLabels = fileLabels,
                        onOpenSearch = {
                            cloudSearchQuery = ""
                            showCloudSearchScreen = true
                        },
                        onQuickFilterClick = vm::setHomeQuickFilter,
                        onOpenCustomiseHome = { pushMenuDestination(MenuDestination.CUSTOMISE_HOME) },
                        onSetHideRecentActivity = vm::setHideRecentActivity,
                        onOpenChats = { pushMenuDestination(MenuDestination.CHATS) },
                        onOpenSharedItems = { pushMenuDestination(MenuDestination.SHARED_ITEMS) },
                        onOpenLinkClick = { showOpenLinkDialog = true },
                        onOpenViewedLink = { record -> openWebOrShareLink(record.url, record.title) },
                        onOpenStorage = { pushMenuDestination(MenuDestination.STORAGE) },
                        onUploadClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        onFileClick = vm::openPreview,
                        onFileMoreClick = { selectedFileForSheet = it },
                        onOpenTransfers = { pushMenuDestination(MenuDestination.TRANSFERS) },
                        onRetryTransfer = vm::retryTransfer,
                        onCameraUploadsClick = {
                            pushMenuDestination(MenuDestination.CAMERA_UPLOADS)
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
                        fileLabels = fileLabels,
                        onNavigateUp = vm::navigateUpFolder,
                        onOpenFolder = vm::openFolder,
                        onFolderMoreClick = { selectedFolderForSheet = it },
                        onFileClick = vm::openPreview,
                        onFileMoreClick = { selectedFileForSheet = it },
                        onToggleGridMode = vm::toggleGridMode,
                        onSortChange = vm::setSort,
                        onToggleSortDirection = vm::toggleSortDirection,
                        onOpenSearch = {
                            cloudSearchQuery = ""
                            showCloudSearchScreen = true
                        },
                        onCreateFolderClick = { showCreateFolderDialog = true },
                        onUploadClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        onDismissSyncBanner = vm::dismissSyncBanner,
                        onAddSyncClick = {
                            pendingTreeTarget = "sync"
                            syncFolderPickerLauncher.launch(null)
                        },
                        onRunSyncNow = vm::runSyncNow,
                        onToggleSync = vm::toggleSync,
                        onDeleteSync = vm::deleteSync,
                        onOpenSettings = { pushMenuDestination(MenuDestination.SYNC_AND_BACKUP) }
                    )
                    2 -> MediaScreen(
                        uiState = uiState,
                        transfers = transfers,
                        fileLabels = fileLabels,
                        cameraUploadsEnabled = cameraUploadsEnabled,
                        hasCameraFolderLinked = !cameraUploadSettings.localCameraFolderUri.isNullOrBlank() ||
                            !cameraUploadSettings.secondaryMediaFolderUri.isNullOrBlank(),
                        hideCameraBanner = hideCameraBanner,
                        gallerySubfolders = gallerySubfolders,
                        onEnableCameraUploads = {
                            pushMenuDestination(MenuDestination.CAMERA_UPLOADS)
                        },
                        onSelectCameraFolder = {
                            pendingTreeTarget = "camera_local"
                            syncFolderPickerLauncher.launch(dcimInitialUri)
                        },
                        onRunCameraBackupNow = vm::runCameraBackupNow,
                        onOpenCameraUploadsSettings = {
                            pushMenuDestination(MenuDestination.CAMERA_UPLOADS)
                        },
                        onDismissCameraBanner = vm::dismissCameraBanner,
                        onPickMediaToUpload = {
                            pendingMediaFromCamera = true
                            val mediaType = if (cameraUploadSettings.fileUploadType == "Photos only") {
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            } else {
                                ActivityResultContracts.PickVisualMedia.ImageAndVideo
                            }
                            mediaPickerLauncher.launch(PickVisualMediaRequest(mediaType))
                        },
                        onGroupingChange = vm::setMediaGrouping,
                        onEnsureSignedUrl = vm::ensureSignedUrl,
                        onFileClick = vm::openPreview,
                        onFileMoreClick = { selectedFileForSheet = it },
                        onCreateAlbum = { name, kind -> vm.createAlbum(name, kind) },
                        onCancelTransfer = vm::cancelTransfer,
                        onRetryTransfer = vm::retryTransfer,
                        onClearCompletedTransfers = vm::clearCompletedTransfers,
                        onBatchDownload = vm::downloadFilesBatch,
                        onBatchShareLink = { files ->
                            if (files.size == 1) {
                                vm.shareFile(files.first()) { generatedShareLink = it }
                            } else {
                                vm.shareMultipleFiles(files) { links ->
                                    generatedShareLink = links.first().copy(
                                        itemName = "${links.size} Kadam Cloud items",
                                        signedUrl = links.joinToString("\n") { "${it.itemName}: ${it.signedUrl}" }
                                    )
                                }
                            }
                        },
                        onBatchShare = { files ->
                            vm.shareMultipleFiles(files) { links ->
                                val title = if (links.size == 1) links.first().itemName else "${links.size} Kadam Cloud items"
                                val body = links.joinToString("\n\n") { "${it.itemName}\n${it.signedUrl}" }
                                launchShareLinks(title, body)
                            }
                        },
                        onBatchSendToChat = { files -> sendToChatFiles = files },
                        onBatchMove = { files -> moveTargetFiles = files },
                        onBatchCopy = { files -> copyTargetFiles = files },
                        onBatchToggleFavourite = vm::setFilesFavourite,
                        onBatchToggleOffline = vm::setFilesOffline,
                        onBatchLabel = { files -> labelTargetFiles = files },
                        onBatchAddToAlbum = { files -> addToAlbumFiles = files },
                        onBatchHideProOnly = { showHideProDialog = true },
                        onBatchTrash = vm::trashFiles,
                        onSelectionModeChange = { isMediaSelectionMode = it },
                        onOverlayScreenChange = { isMediaOverlayOpen = it }
                    )
                    3 -> MenuScreen(
                        uiState = uiState,
                        storageBreakdown = storageBreakdown,
                        activeTransfersCount = activeTransfersCount,
                        onNavigate = { pushMenuDestination(it) },
                        onScanDocClick = { launchDocScanner() },
                        onLogOut = vm::signOut
                    )
                }
                }
            }
        }
    }

    // Bottom Sheets & Dialogs
    if (showCreateSheet) {
        CreateAndUploadSheet(
            showCreateFolderOption = (bottomTab == 1),
            onDismiss = { showCreateSheet = false },
            onUploadFiles = { filePickerLauncher.launch(arrayOf("*/*")) },
            onUploadFolder = {
                pendingTreeTarget = "upload_folder"
                syncFolderPickerLauncher.launch(null)
            },
            onCreateFolder = { showCreateFolderDialog = true },
            onScanDoc = { launchDocScanner() },
            onCapture = { launchCameraCapture() },
            onNewTextFile = { showNewTextFileDialog = true },
            onOpenLink = { showOpenLinkDialog = true },
            onAddNewSync = {
                pendingTreeTarget = "sync"
                syncFolderPickerLauncher.launch(null)
            },
            onAddNewBackup = {
                pendingTreeTarget = "backup"
                syncFolderPickerLauncher.launch(null)
            },
            onNewChat = { showNewChatDialog = true }
        )
    }

    if (showNewTextFileDialog) {
        NewTextFileModal(
            onDismiss = { showNewTextFileDialog = false },
            onCreate = { fileName, content ->
                showNewTextFileDialog = false
                vm.createNewTextFile(fileName, content)
            }
        )
    }

    if (showOpenLinkDialog) {
        OpenLinkModal(
            onDismiss = { showOpenLinkDialog = false },
            onOpenUrl = { url ->
                showOpenLinkDialog = false
                openWebOrShareLink(url)
            }
        )
    }

    if (showNewChatDialog) {
        NewChatModal(
            contacts = uiState.contacts,
            onDismiss = { showNewChatDialog = false },
            onStartChat = { name, email ->
                showNewChatDialog = false
                vm.startNewChat(name, email)
                pushMenuDestination(MenuDestination.CHATS)
            }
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
            signedUrl = uiState.signedUrls[file.id],
            label = fileLabels[file.id],
            onDismiss = { selectedFileForSheet = null },
            onInfo = { infoTargetFile = file },
            onToggleFavourite = { vm.toggleFileFavourite(file) },
            onLabel = { labelTargetFiles = listOf(file) },
            onAddToAlbumOrPlaylist = { addToAlbumFiles = listOf(file) },
            onOpenWith = {
                vm.resolveOpenWithTarget(file) { local, signed ->
                    launchOpenExternal(file, local, signed)
                }
            },
            onDownload = { vm.downloadFileToDevice(file) },
            onCopyToOffline = {
                if (file.isOffline) vm.removeOffline(file) else vm.downloadOffline(file)
            },
            onShareLink = { vm.shareFile(file) { generatedShareLink = it } },
            onShare = {
                vm.shareFile(file) { link ->
                    launchShareLinks(link.itemName, link.signedUrl)
                }
            },
            onSendToChat = { sendToChatFiles = listOf(file) },
            onRename = { renameTargetFile = file },
            onHideProOnly = { showHideProDialog = true },
            onMove = { moveTargetFiles = listOf(file) },
            onCopy = { copyTargetFiles = listOf(file) },
            onTrash = { vm.trashFile(file) }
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

    if (moveTargetFiles.isNotEmpty()) {
        MoveToFolderModal(
            title = if (moveTargetFiles.size == 1) "Move to folder" else "Move ${moveTargetFiles.size} items",
            folders = uiState.activeFolders,
            onDismiss = { moveTargetFiles = emptyList() },
            onSelectFolder = { targetId ->
                val files = moveTargetFiles
                moveTargetFiles = emptyList()
                if (files.size == 1) {
                    vm.moveFile(files.first(), targetId)
                } else {
                    vm.moveFiles(files, targetId)
                }
            }
        )
    }

    if (copyTargetFiles.isNotEmpty()) {
        MoveToFolderModal(
            title = if (copyTargetFiles.size == 1) "Copy to folder" else "Copy ${copyTargetFiles.size} items",
            folders = uiState.activeFolders,
            onDismiss = { copyTargetFiles = emptyList() },
            onSelectFolder = { targetId ->
                val files = copyTargetFiles
                copyTargetFiles = emptyList()
                if (files.size == 1) {
                    vm.copyFile(files.first(), targetId)
                } else {
                    vm.copyFiles(files, targetId)
                }
            }
        )
    }

    if (labelTargetFiles.isNotEmpty()) {
        val currentLabel = if (labelTargetFiles.size == 1) fileLabels[labelTargetFiles.first().id] else null
        LabelPickerModal(
            initialLabel = currentLabel,
            onDismiss = { labelTargetFiles = emptyList() },
            onApplyLabel = { label ->
                val ids = labelTargetFiles.map { it.id }
                labelTargetFiles = emptyList()
                vm.setFileLabels(ids, label)
            }
        )
    }

    if (sendToChatFiles.isNotEmpty()) {
        SendToChatModal(
            itemCount = sendToChatFiles.size,
            threads = chatThreads,
            onDismiss = { sendToChatFiles = emptyList() },
            onSelectThread = { thread, note ->
                val files = sendToChatFiles
                sendToChatFiles = emptyList()
                vm.sendFilesToChat(thread.id, thread.title, thread.contactEmail, files, note)
            }
        )
    }

    if (showHideProDialog) {
        ProOnlyFeatureModal(
            featureName = "Hide",
            onDismiss = { showHideProDialog = false },
            onUpgrade = {
                showHideProDialog = false
                pushMenuDestination(MenuDestination.UPGRADE)
            }
        )
    }

    if (addToAlbumFiles.isNotEmpty()) {
        val kind = if (addToAlbumFiles.all { it.category == "video" || it.category == "audio" }) "playlist" else "album"
        AddToAlbumModal(
            albums = uiState.albums,
            preferredKind = kind,
            onDismiss = { addToAlbumFiles = emptyList() },
            onSelectAlbum = { album ->
                val files = addToAlbumFiles
                addToAlbumFiles = emptyList()
                if (files.size == 1) {
                    vm.addFileToAlbum(album.id, files.first().id)
                } else {
                    vm.addFilesToAlbum(album.id, files)
                }
            },
            onCreateNew = { name, createKind ->
                val files = addToAlbumFiles
                addToAlbumFiles = emptyList()
                if (files.size == 1) {
                    vm.createAlbum(name, createKind, initialFileId = files.first().id)
                } else {
                    vm.createAlbumWithFiles(name, createKind, files)
                }
            }
        )
    }

    infoTargetFile?.let { file ->
        val folderName = file.folderId?.let { id ->
            uiState.activeFolders.firstOrNull { it.id == id }?.name
        }
        FileInfoModal(
            file = file,
            folderName = folderName,
            label = fileLabels[file.id],
            onDismiss = { infoTargetFile = null }
        )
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
            onOpenExternal = { local, signed -> launchOpenExternal(previewFile, local, signed) },
            onDelete = {
                vm.closePreview()
                vm.trashFile(previewFile)
            }
        )
    }
}

@Composable
private fun KadamBottomNavigationBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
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
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                        contentDescription = stringResource(R.string.nav_home)
                    )
                },
                label = {
                    Text(
                        stringResource(R.string.nav_home),
                        fontSize = 11.5.sp,
                        fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = navColors,
                modifier = Modifier.testTag("nav_home")
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == 1) Icons.Filled.Folder else Icons.Outlined.Folder,
                        contentDescription = stringResource(R.string.nav_drive)
                    )
                },
                label = {
                    Text(
                        stringResource(R.string.nav_drive),
                        fontSize = 11.5.sp,
                        fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = navColors,
                modifier = Modifier.testTag("nav_drive")
            )
            NavigationBarItem(
                selected = selectedTab == 2,
                onClick = { onSelectTab(2) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == 2) Icons.Filled.Image else Icons.Outlined.Image,
                        contentDescription = stringResource(R.string.nav_media)
                    )
                },
                label = {
                    Text(
                        stringResource(R.string.nav_media),
                        fontSize = 11.5.sp,
                        fontWeight = if (selectedTab == 2) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = navColors,
                modifier = Modifier.testTag("nav_media")
            )
            NavigationBarItem(
                selected = selectedTab == 3,
                onClick = { onSelectTab(3) },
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
                        fontWeight = if (selectedTab == 3) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = navColors,
                modifier = Modifier.testTag("nav_menu")
            )
        }
    }
}
