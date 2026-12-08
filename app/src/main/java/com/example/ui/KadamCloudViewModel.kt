package com.example.ui

import android.app.Application
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import coil.memory.MemoryCache
import com.example.data.model.AchievementRewards
import com.example.data.model.AlbumItem
import com.example.data.model.AuthSession
import com.example.data.model.CameraUploadSettings
import com.example.data.model.ChatSettings
import com.example.data.model.ChatThread
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.HomeCustomizationSettings
import com.example.data.model.HomeSectionType
import com.example.data.model.MediaAlbum
import com.example.data.model.MediaTimelineGrouping
import com.example.data.model.SharedLink
import com.example.data.model.SortDirection
import com.example.data.model.SortField
import com.example.data.model.StorageBreakdown
import com.example.data.model.SyncBackupSettings
import com.example.data.model.SyncConfig
import com.example.data.model.TransferTask
import com.example.data.model.UserProfile
import com.example.data.model.ViewedLinkRecord
import com.example.data.remote.SupabaseConfig
import com.example.data.repository.KadamCloudRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data object Unauthenticated : AuthUiState
    data class Authenticated(val session: AuthSession) : AuthUiState
}

enum class HomeQuickFilter {
    ALL, FAVOURITES, AUDIO, OFFLINE
}

data class KadamCloudUiState(
    val profile: UserProfile? = null,
    val folders: List<CloudFolder> = emptyList(),
    val files: List<CloudFile> = emptyList(),
    val sharedLinks: List<SharedLink> = emptyList(),
    val albums: List<MediaAlbum> = emptyList(),
    val albumItems: List<AlbumItem> = emptyList(),
    val contacts: List<ContactItem> = emptyList(),
    val syncConfigs: List<SyncConfig> = emptyList(),
    val currentFolderId: String? = null,
    val sortField: SortField = SortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
    val homeQuickFilter: HomeQuickFilter = HomeQuickFilter.ALL,
    val mediaGrouping: MediaTimelineGrouping = MediaTimelineGrouping.ALL,
    val searchQuery: String = "",
    val signedUrls: Map<String, String> = emptyMap(),
    val isLoading: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
    val snackbarMessage: String? = null,
    val previewFile: CloudFile? = null,
    val previewSignedUrl: String? = null,
    val previewLocalFile: File? = null,
    val avatarSignedUrl: String? = null,
    val isUpdatingAvatar: Boolean = false,
    val recoveryKey: String = ""
) {
    val activeFolders: List<CloudFolder>
        get() = folders.filter { !it.isTrashed }

    val activeFiles: List<CloudFile>
        get() = files.filter { !it.isTrashed }

    val trashedFolders: List<CloudFolder>
        get() = folders.filter { it.isTrashed }

    val trashedFiles: List<CloudFile>
        get() = files.filter { it.isTrashed }

    val quotaBytes: Long
        get() = profile?.storageQuotaBytes ?: 21_474_836_480L
}

class KadamCloudViewModel(application: Application) : AndroidViewModel(application) {

    val repository = KadamCloudRepository(application.applicationContext)

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _uiState = MutableStateFlow(KadamCloudUiState())
    val uiState: StateFlow<KadamCloudUiState> = _uiState.asStateFlow()

    private var inFlightAvatarUri: String? = null

    val transfers: StateFlow<List<TransferTask>> = repository.transfers

    val cameraUploadsEnabled: StateFlow<Boolean> = repository.cameraUploadsEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideCameraBanner: StateFlow<Boolean> = repository.hideCameraBannerFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideSyncBanner: StateFlow<Boolean> = repository.hideSyncBannerFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isGridMode: StateFlow<Boolean> = repository.gridModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val themeMode: StateFlow<String> = repository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Dark")

    val hideRecentActivity: StateFlow<Boolean> = repository.hideRecentActivityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val gallerySubfolders: StateFlow<Boolean> = repository.gallerySubfoldersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val audioBackground: StateFlow<Boolean> = repository.audioBackgroundFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val passcodePin: StateFlow<String?> = repository.passcodePinFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cameraUploadSettings: StateFlow<CameraUploadSettings> = repository.cameraUploadSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CameraUploadSettings())

    val syncBackupSettings: StateFlow<SyncBackupSettings> = repository.syncBackupSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncBackupSettings())

    val chatSettings: StateFlow<ChatSettings> = repository.chatSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChatSettings())

    val lastSessionLabel: StateFlow<String> = repository.lastSessionLabelFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Today")

    val achievementRewards: StateFlow<AchievementRewards> = repository.achievementRewardsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AchievementRewards())

    val chatThreads: StateFlow<List<ChatThread>> = repository.chatThreadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fileLabels: StateFlow<Map<String, String>> = repository.fileLabelsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val homeCustomization: StateFlow<HomeCustomizationSettings> = repository.homeCustomizationFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeCustomizationSettings())

    val viewedLinks: StateFlow<List<ViewedLinkRecord>> = repository.viewedLinksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _debrisCacheBytes = MutableStateFlow(repository.offlineFileManager.totalDebrisCacheBytes())
    val debrisCacheBytes: StateFlow<Long> = _debrisCacheBytes.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()
    private val cameraBackupMutex = Mutex()

    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    init {
        viewModelScope.launch {
            var checkedInitialPin = false
            repository.sessionFlow.collectLatest { session ->
                if (session == null) {
                    invalidateAvatarImageCache(_uiState.value.avatarSignedUrl)
                    _authState.value = AuthUiState.Unauthenticated
                    _uiState.value = KadamCloudUiState()
                    _isAppLocked.value = false
                } else {
                    _authState.value = AuthUiState.Authenticated(session)
                    if (!checkedInitialPin) {
                        checkedInitialPin = true
                        if (!passcodePin.value.isNullOrBlank()) {
                            _isAppLocked.value = true
                        }
                    }
                    refreshAll()
                }
            }
        }
        viewModelScope.launch {
            var initialized = false
            repository.passcodePinFlow.collectLatest { pin ->
                if (!initialized) {
                    initialized = true
                    if (!pin.isNullOrBlank() && _authState.value is AuthUiState.Authenticated) {
                        _isAppLocked.value = true
                    }
                }
            }
        }
    }

    fun clearAuthMessages() {
        _uiState.update { it.copy(authError = null, authNotice = null) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(authError = "Please enter your email and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            val res = repository.signIn(email, password)
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(isAuthBusy = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Unable to sign in."
                        )
                    }
                }
            )
        }
    }

    fun signUp(fullName: String, email: String, password: String) {
        if (fullName.isBlank() || email.isBlank() || password.length < 6) {
            _uiState.update {
                it.copy(authError = "Enter your full name, a valid email, and a password of at least 6 characters.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            val res = repository.signUp(email, password, fullName)
            res.fold(
                onSuccess = { session ->
                    if (session == null) {
                        _uiState.update {
                            it.copy(
                                isAuthBusy = false,
                                authNotice = "Account created! Check your email to confirm, then sign in."
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isAuthBusy = false) }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Unable to create account."
                        )
                    }
                }
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
        }
    }

    fun sendPasswordReset(email: String) {
        val trimmed = email.trim()
        if (!trimmed.contains("@") || !trimmed.contains(".")) {
            _uiState.update { it.copy(authError = "Enter a valid email address to reset your password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            repository.sendPasswordReset(trimmed).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authNotice = "Password reset link sent to $trimmed."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            authError = err.message ?: "Unable to send password reset email."
                        )
                    }
                }
            )
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val profileRes = repository.fetchProfile()
            val foldersRes = repository.fetchAllFolders()
            val filesRes = repository.fetchAllFiles()
            val links = repository.fetchSharedLinks().getOrNull()
            val albums = repository.fetchAlbums().getOrNull()
            val albumItems = repository.fetchAlbumItems().getOrNull()
            val contacts = repository.fetchContacts().getOrNull()
            val syncs = repository.fetchSyncConfigs().getOrNull()

            val firstError = profileRes.exceptionOrNull()
                ?: foldersRes.exceptionOrNull()
                ?: filesRes.exceptionOrNull()

            val loadedProfile = profileRes.getOrNull()
            val resolvedAvatar = repository.resolveAvatarSignedUrl(loadedProfile?.avatarPath)
            val recovery = loadedProfile?.id?.let { repository.getOrCreateRecoveryKey(it) } ?: _uiState.value.recoveryKey

            val previousAvatarUrl = _uiState.value.avatarSignedUrl
            val previousAvatarPath = _uiState.value.profile?.avatarPath
            val nextAvatarUrl = when {
                loadedProfile == null -> previousAvatarUrl
                loadedProfile.avatarPath.isNullOrBlank() -> null
                resolvedAvatar != null -> resolvedAvatar
                loadedProfile.avatarPath == previousAvatarPath -> previousAvatarUrl
                else -> null
            }
            if (previousAvatarUrl != null && (nextAvatarUrl != previousAvatarUrl || loadedProfile?.avatarPath != previousAvatarPath)) {
                invalidateAvatarImageCache(previousAvatarUrl)
            }

            _uiState.update { state ->
                state.copy(
                    profile = loadedProfile ?: state.profile,
                    folders = foldersRes.getOrNull() ?: state.folders,
                    files = filesRes.getOrNull() ?: state.files,
                    sharedLinks = links ?: state.sharedLinks,
                    albums = albums ?: state.albums,
                    albumItems = albumItems ?: state.albumItems,
                    contacts = contacts ?: state.contacts,
                    syncConfigs = syncs ?: state.syncConfigs,
                    avatarSignedUrl = nextAvatarUrl,
                    recoveryKey = recovery,
                    isLoading = false,
                    snackbarMessage = firstError?.message ?: state.snackbarMessage
                )
            }

            // Preload signed URLs for media thumbnails
            val mediaFiles = (_uiState.value.activeFiles).filter { it.category == "image" || it.category == "video" }
            preloadSignedUrls(mediaFiles.take(30))

            if (foldersRes.isSuccess && filesRes.isSuccess) {
                val camSettings = cameraUploadSettings.value
                if (camSettings.enabled && (!camSettings.localCameraFolderUri.isNullOrBlank() || !camSettings.secondaryMediaFolderUri.isNullOrBlank())) {
                    runCameraFoldersBackup(camSettings, showStatusMessages = false)
                }
            }
        }
    }

    private fun preloadSignedUrls(files: List<CloudFile>) {
        files.forEach { file ->
            if (_uiState.value.signedUrls.containsKey(file.id)) return@forEach
            viewModelScope.launch {
                repository.getSignedUrl(file, 3600).onSuccess { url ->
                    _uiState.update { state ->
                        state.copy(signedUrls = state.signedUrls + (file.id to url))
                    }
                }
            }
        }
    }

    fun ensureSignedUrl(file: CloudFile) {
        if (_uiState.value.signedUrls.containsKey(file.id)) return
        viewModelScope.launch {
            repository.getSignedUrl(file, 3600).onSuccess { url ->
                _uiState.update { state ->
                    state.copy(signedUrls = state.signedUrls + (file.id to url))
                }
            }
        }
    }

    fun storageBreakdown(): StorageBreakdown {
        val state = _uiState.value
        return repository.computeStorageBreakdown(state.files, state.quotaBytes)
    }

    // Navigation & Filtering
    fun openFolder(folderId: String?) {
        _uiState.update { it.copy(currentFolderId = folderId) }
    }

    fun navigateUpFolder(): Boolean {
        val currentId = _uiState.value.currentFolderId ?: return false
        val currentFolder = _uiState.value.folders.firstOrNull { it.id == currentId }
        _uiState.update { it.copy(currentFolderId = currentFolder?.parentId) }
        return true
    }

    fun folderBreadcrumbs(): List<CloudFolder> {
        val all = _uiState.value.folders.associateBy { it.id }
        val chain = mutableListOf<CloudFolder>()
        var cursorId = _uiState.value.currentFolderId
        var guard = 0
        while (cursorId != null && guard < 20) {
            val f = all[cursorId] ?: break
            chain.add(0, f)
            cursorId = f.parentId
            guard++
        }
        return chain
    }

    fun setSort(field: SortField, direction: SortDirection) {
        _uiState.update { it.copy(sortField = field, sortDirection = direction) }
    }

    fun toggleSortDirection() {
        _uiState.update {
            val next = if (it.sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
            it.copy(sortDirection = next)
        }
    }

    fun setHomeQuickFilter(filter: HomeQuickFilter) {
        _uiState.update {
            val next = if (it.homeQuickFilter == filter) HomeQuickFilter.ALL else filter
            it.copy(homeQuickFilter = next)
        }
    }

    fun setMediaGrouping(grouping: MediaTimelineGrouping) {
        _uiState.update { it.copy(mediaGrouping = grouping) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleGridMode() {
        viewModelScope.launch {
            repository.setGridMode(!isGridMode.value)
        }
    }

    fun dismissCameraBanner() {
        viewModelScope.launch { repository.setHideCameraBanner(true) }
    }

    fun dismissSyncBanner() {
        viewModelScope.launch { repository.setHideSyncBanner(true) }
    }

    fun checkCameraPauseReason(settings: CameraUploadSettings): String? =
        repository.checkCameraUploadPauseReason(settings)

    fun checkCameraUploadsOnResume() {
        if (_authState.value !is AuthUiState.Authenticated) return
        val settings = cameraUploadSettings.value
        if (!settings.enabled) return
        if (settings.localCameraFolderUri.isNullOrBlank() && settings.secondaryMediaFolderUri.isNullOrBlank()) return
        viewModelScope.launch {
            runCameraFoldersBackup(settings, showStatusMessages = false)
        }
    }

    fun runCameraBackupNow() {
        viewModelScope.launch {
            val settings = cameraUploadSettings.value
            if (!settings.enabled) {
                showMessage("Enable Camera uploads first")
                return@launch
            }
            runCameraFoldersBackup(settings, showStatusMessages = true)
        }
    }

    fun enableCameraUploads(enabled: Boolean) {
        viewModelScope.launch {
            repository.setCameraUploadsEnabled(enabled)
            if (enabled) {
                val settings = cameraUploadSettings.value.copy(enabled = true)
                val pauseReason = repository.checkCameraUploadPauseReason(settings)
                if (pauseReason != null) {
                    showMessage(pauseReason)
                } else if (!settings.localCameraFolderUri.isNullOrBlank() || !settings.secondaryMediaFolderUri.isNullOrBlank()) {
                    runCameraFoldersBackup(settings, showStatusMessages = true)
                } else {
                    showMessage("Select your Camera folder (DCIM) to start uploading")
                }
            } else {
                showMessage("Camera uploads paused")
            }
        }
    }

    fun setCameraHowToUpload(mode: String) {
        viewModelScope.launch {
            repository.setCameraHowToUpload(mode)
            val updated = cameraUploadSettings.value.copy(howToUpload = mode)
            if (updated.enabled && (!updated.localCameraFolderUri.isNullOrBlank() || !updated.secondaryMediaFolderUri.isNullOrBlank())) {
                if (repository.checkCameraUploadPauseReason(updated) == null) {
                    runCameraFoldersBackup(updated, showStatusMessages = false)
                }
            }
        }
    }

    fun setCameraChargingOnly(chargingOnly: Boolean) {
        viewModelScope.launch {
            repository.setCameraChargingOnly(chargingOnly)
            val updated = cameraUploadSettings.value.copy(uploadOnlyWhileCharging = chargingOnly)
            if (updated.enabled && (!updated.localCameraFolderUri.isNullOrBlank() || !updated.secondaryMediaFolderUri.isNullOrBlank())) {
                if (repository.checkCameraUploadPauseReason(updated) == null) {
                    runCameraFoldersBackup(updated, showStatusMessages = false)
                }
            }
        }
    }

    fun setCameraFileType(fileType: String) {
        viewModelScope.launch {
            repository.setCameraFileType(fileType)
            val updated = cameraUploadSettings.value.copy(fileUploadType = fileType)
            if (updated.enabled && (!updated.localCameraFolderUri.isNullOrBlank() || !updated.secondaryMediaFolderUri.isNullOrBlank())) {
                if (repository.checkCameraUploadPauseReason(updated) == null) {
                    runCameraFoldersBackup(updated, showStatusMessages = false)
                }
            }
        }
    }

    fun setCameraIncludeLocation(include: Boolean) {
        viewModelScope.launch { repository.setCameraIncludeLocation(include) }
    }

    fun setCameraVideoQuality(quality: String) {
        viewModelScope.launch { repository.setCameraVideoQuality(quality) }
    }

    fun setCameraKeepDeviceNames(keep: Boolean) {
        viewModelScope.launch { repository.setCameraKeepDeviceNames(keep) }
    }

    fun setCameraLocalFolder(treeUri: String, pathLabel: String) {
        viewModelScope.launch {
            repository.setCameraLocalFolder(treeUri, pathLabel)
            val updated = cameraUploadSettings.value.copy(
                localCameraFolderUri = treeUri,
                localCameraFolderPath = pathLabel
            )
            if (updated.enabled) {
                runCameraFoldersBackup(updated, showStatusMessages = true)
            } else {
                showMessage("Local camera folder set to $pathLabel")
            }
        }
    }

    fun setCameraRemoteFolder(folder: CloudFolder?) {
        viewModelScope.launch {
            if (folder == null) {
                repository.setCameraRemoteFolder(null, "Camera uploads")
                showMessage("Kadam Cloud Camera uploads folder set to Camera uploads")
            } else {
                repository.setCameraRemoteFolder(folder.id, folder.name)
                showMessage("Camera uploads folder set to ${folder.name}")
            }
        }
    }

    fun setCameraSecondaryFolder(treeUri: String?, label: String?) {
        viewModelScope.launch {
            repository.setCameraSecondaryFolder(treeUri, label)
            if (treeUri != null && cameraUploadSettings.value.enabled) {
                val updated = cameraUploadSettings.value.copy(
                    secondaryMediaFolderUri = treeUri,
                    secondaryMediaFolderLabel = label
                )
                runCameraFoldersBackup(updated, showStatusMessages = true)
            } else if (treeUri == null) {
                showMessage("Secondary media uploads disabled")
            } else {
                showMessage("Secondary media folder set to ${label ?: "Selected folder"}")
            }
        }
    }

    private suspend fun runCameraFoldersBackup(
        settings: CameraUploadSettings,
        showStatusMessages: Boolean = true
    ) {
        cameraBackupMutex.withLock {
            if (!settings.enabled) return
            if (settings.localCameraFolderUri.isNullOrBlank() && settings.secondaryMediaFolderUri.isNullOrBlank()) {
                if (showStatusMessages) {
                    showMessage("Select your Camera folder (DCIM) to start automatic uploads")
                }
                return
            }
            val pauseReason = repository.checkCameraUploadPauseReason(settings)
            if (pauseReason != null) {
                if (showStatusMessages) showMessage(pauseReason)
                return
            }
            val targetRes = repository.ensureCameraTargetFolder(settings, _uiState.value.activeFolders)
            val targetFolder = targetRes.getOrElse {
                if (showStatusMessages) showMessage(it.message ?: "Unable to prepare Camera uploads folder")
                return
            }
            if (_uiState.value.folders.none { it.id == targetFolder.id }) {
                _uiState.update { it.copy(folders = it.folders + targetFolder) }
            }
            val existingInFolder = _uiState.value.activeFiles.filter { it.folderId == targetFolder.id }
            var queuedTotal = 0
            var scanError: Throwable? = null

            settings.localCameraFolderUri?.let { uri ->
                repository.scanAndUploadCameraFolder(uri, targetFolder.id, settings, existingInFolder) { created ->
                    _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
                    ensureSignedUrl(created)
                }.onSuccess { queuedTotal += it }
                    .onFailure { scanError = it }
            }
            settings.secondaryMediaFolderUri?.let { uri ->
                repository.scanAndUploadCameraFolder(uri, targetFolder.id, settings, existingInFolder) { created ->
                    _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
                    ensureSignedUrl(created)
                }.onSuccess { queuedTotal += it }
                    .onFailure { if (scanError == null) scanError = it }
            }

            if (queuedTotal > 0) {
                showMessage("Uploading $queuedTotal camera items to \"${targetFolder.name}\"...")
            } else if (scanError != null) {
                if (showStatusMessages) {
                    showMessage(scanError?.message ?: "Unable to read selected camera folder")
                }
            } else if (showStatusMessages) {
                showMessage("Camera folder is up to date")
            }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
            showMessage("Theme set to $mode")
        }
    }

    fun setHideRecentActivity(hide: Boolean) {
        viewModelScope.launch { repository.setHideRecentActivity(hide) }
    }

    fun setGallerySubfolders(enabled: Boolean) {
        viewModelScope.launch { repository.setGallerySubfolders(enabled) }
    }

    fun setAudioBackground(enabled: Boolean) {
        viewModelScope.launch { repository.setAudioBackground(enabled) }
    }

    fun setPasscodePin(pin: String?) {
        viewModelScope.launch {
            repository.setPasscodePin(pin)
            _isAppLocked.value = false
            showMessage(if (pin.isNullOrBlank()) "Passcode lock disabled" else "Passcode lock enabled")
        }
    }

    fun unlockWithPin(entered: String): Boolean {
        val actual = passcodePin.value
        return if (actual == null || entered == actual) {
            _isAppLocked.value = false
            true
        } else {
            false
        }
    }

    fun changePassword(newPassword: String) {
        if (newPassword.length < 6) {
            showMessage("Password must be at least 6 characters")
            return
        }
        viewModelScope.launch {
            repository.updatePassword(newPassword).fold(
                onSuccess = { showMessage("Password updated") },
                onFailure = { showMessage(it.message ?: "Failed to update password") }
            )
        }
    }

    fun deleteAccountAndSignOut() {
        viewModelScope.launch {
            val state = _uiState.value
            repository.deleteAllUserDataAndSignOut(state.files, state.folders)
            showMessage("Cloud files deleted and signed out")
        }
    }

    // Folder & File Mutations
    fun createFolder(name: String, parentId: String? = _uiState.value.currentFolderId) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(name, parentId).fold(
                onSuccess = { folder ->
                    _uiState.update { it.copy(folders = it.folders + folder) }
                    showMessage("Folder \"${folder.name}\" created")
                },
                onFailure = { showMessage(it.message ?: "Failed to create folder") }
            )
        }
    }

    fun renameFolder(folder: CloudFolder, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameFolder(folder.id, newName).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(folders = s.folders.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Renamed to \"${updated.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Rename failed") }
            )
        }
    }

    fun toggleFolderFavourite(folder: CloudFolder) {
        viewModelScope.launch {
            repository.toggleFolderFavourite(folder).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(folders = s.folders.map { if (it.id == updated.id) updated else it })
                    }
                },
                onFailure = { showMessage(it.message ?: "Action failed") }
            )
        }
    }

    private fun collectDescendantFolderIds(
        rootFolderIds: Collection<String>,
        allFolders: List<CloudFolder>
    ): Set<String> {
        val result = linkedSetOf<String>()
        val queue = ArrayDeque(rootFolderIds)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (result.add(current)) {
                allFolders.filter { it.parentId == current }.forEach { child ->
                    queue.addLast(child.id)
                }
            }
        }
        return result
    }

    private fun folderDepth(folderId: String, folderById: Map<String, CloudFolder>): Int {
        var depth = 0
        var current = folderById[folderId]?.parentId
        val visited = mutableSetOf(folderId)
        while (current != null && visited.add(current)) {
            depth++
            current = folderById[current]?.parentId
        }
        return depth
    }

    fun trashFolder(folder: CloudFolder) {
        viewModelScope.launch {
            val allFolders = _uiState.value.folders
            val descendantFolderIds = collectDescendantFolderIds(listOf(folder.id), allFolders)
            val childFiles = _uiState.value.files.filter { !it.isTrashed && it.folderId in descendantFolderIds }
            val childSubfolders = allFolders.filter {
                !it.isTrashed && it.id != folder.id && it.id in descendantFolderIds
            }

            val rootResult = repository.trashFolder(folder.id)
            rootResult.fold(
                onSuccess = { updatedRoot ->
                    val (updatedFiles, updatedSubfolders) = coroutineScope {
                        val fileJobs = childFiles.map { file ->
                            async { repository.trashFile(file.id).getOrNull() }
                        }
                        val subJobs = childSubfolders.map { sub ->
                            async { repository.trashFolder(sub.id).getOrNull() }
                        }
                        fileJobs.awaitAll().filterNotNull().associateBy { it.id } to
                            subJobs.awaitAll().filterNotNull().associateBy { it.id }
                    }
                    _uiState.update { s ->
                        s.copy(
                            folders = s.folders.map { item ->
                                when (item.id) {
                                    updatedRoot.id -> updatedRoot
                                    else -> updatedSubfolders[item.id] ?: item
                                }
                            },
                            files = s.files.map { f -> updatedFiles[f.id] ?: f }
                        )
                    }
                    showMessage("Moved \"${folder.name}\" to Rubbish bin")
                },
                onFailure = { showMessage(it.message ?: "Move to bin failed") }
            )
        }
    }

    fun restoreFolder(folder: CloudFolder) {
        viewModelScope.launch {
            val allFolders = _uiState.value.folders
            val descendantFolderIds = collectDescendantFolderIds(listOf(folder.id), allFolders)
            val childFiles = _uiState.value.files.filter { it.isTrashed && it.folderId in descendantFolderIds }
            val childSubfolders = allFolders.filter {
                it.isTrashed && it.id != folder.id && it.id in descendantFolderIds
            }

            repository.restoreFolder(folder.id).fold(
                onSuccess = { updatedRoot ->
                    val (updatedFiles, updatedSubfolders) = coroutineScope {
                        val subJobs = childSubfolders.map { sub ->
                            async { repository.restoreFolder(sub.id).getOrNull() }
                        }
                        val fileJobs = childFiles.map { file ->
                            async { repository.restoreFile(file.id).getOrNull() }
                        }
                        fileJobs.awaitAll().filterNotNull().associateBy { it.id } to
                            subJobs.awaitAll().filterNotNull().associateBy { it.id }
                    }
                    _uiState.update { s ->
                        s.copy(
                            folders = s.folders.map { item ->
                                when (item.id) {
                                    updatedRoot.id -> updatedRoot
                                    else -> updatedSubfolders[item.id] ?: item
                                }
                            },
                            files = s.files.map { f -> updatedFiles[f.id] ?: f }
                        )
                    }
                    showMessage("Restored \"${folder.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Restore failed") }
            )
        }
    }

    fun deleteFolderForever(folder: CloudFolder) {
        viewModelScope.launch {
            val allFolders = _uiState.value.folders
            val folderById = allFolders.associateBy { it.id }
            val descendantFolderIds = collectDescendantFolderIds(listOf(folder.id), allFolders)
            val childFiles = _uiState.value.files.filter { it.folderId in descendantFolderIds }

            val fileResults = coroutineScope {
                childFiles.map { file ->
                    async { file.id to repository.deleteFileForever(file) }
                }.awaitAll()
            }
            val deletedFileIds = fileResults.filter { it.second.isSuccess }.map { it.first }.toSet()
            val firstFileError = fileResults.firstOrNull { it.second.isFailure }?.second?.exceptionOrNull()

            if (deletedFileIds.isNotEmpty()) {
                _uiState.update { s ->
                    s.copy(
                        files = s.files.filterNot { it.id in deletedFileIds },
                        albumItems = s.albumItems.filterNot { it.fileId in deletedFileIds },
                        sharedLinks = s.sharedLinks.filterNot { it.fileId in deletedFileIds },
                        signedUrls = s.signedUrls - deletedFileIds
                    )
                }
            }

            if (firstFileError != null) {
                showMessage(firstFileError.message ?: "Failed to delete folder files from Supabase")
                return@launch
            }

            val orderedFolderIds = descendantFolderIds.sortedByDescending { id ->
                folderDepth(id, folderById)
            }
            val deletedFolderIds = linkedSetOf<String>()
            var folderError: Throwable? = null
            for (folderId in orderedFolderIds) {
                val res = repository.deleteFolderForever(folderId)
                if (res.isSuccess) {
                    deletedFolderIds.add(folderId)
                } else if (folderError == null) {
                    folderError = res.exceptionOrNull()
                }
            }

            if (deletedFolderIds.isNotEmpty()) {
                _uiState.update { s ->
                    s.copy(
                        folders = s.folders.filterNot { it.id in deletedFolderIds },
                        sharedLinks = s.sharedLinks.filterNot { it.folderId in deletedFolderIds }
                    )
                }
            }

            if (folderError == null) {
                showMessage("Deleted \"${folder.name}\"")
            } else {
                showMessage(folderError.message ?: "Delete failed")
            }
        }
    }

    fun uploadUris(uris: List<Uri>, targetFolderId: String? = _uiState.value.currentFolderId) {
        if (uris.isEmpty()) return
        uris.forEach { uri ->
            repository.enqueueUpload(uri, targetFolderId) { created ->
                _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
                if (created.category == "image" || created.category == "video") {
                    ensureSignedUrl(created)
                }
            }
        }
        showMessage(
            if (uris.size == 1) "Uploading file..." else "Uploading ${uris.size} files..."
        )
    }

    fun uploadCameraPickedMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val settings = cameraUploadSettings.value
            val pauseReason = repository.checkCameraUploadPauseReason(settings)
            if (pauseReason != null) {
                showMessage(pauseReason)
                return@launch
            }
            val folderRes = repository.ensureCameraTargetFolder(settings, _uiState.value.activeFolders)
            val targetFolder = folderRes.getOrElse {
                showMessage(it.message ?: "Unable to prepare Camera uploads folder")
                return@launch
            }
            if (_uiState.value.folders.none { it.id == targetFolder.id }) {
                _uiState.update { it.copy(folders = it.folders + targetFolder) }
            }
            val contentResolver = getApplication<Application>().contentResolver
            uris.forEachIndexed { index, uri ->
                val mime = contentResolver.getType(uri)
                val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
                    ?: if (mime?.startsWith("video/") == true) "mp4" else "jpg"
                val overrideName = if (settings.keepDeviceFileNames) {
                    null
                } else {
                    "KadamCam_${System.currentTimeMillis()}_${index + 1}.$ext"
                }
                repository.enqueueUpload(uri, targetFolder.id, overrideFileName = overrideName) { created ->
                    _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
                    ensureSignedUrl(created)
                }
            }
            showMessage("Uploading ${uris.size} item(s) to \"${targetFolder.name}\"...")
        }
    }

    fun uploadCameraScan(uri: Uri) {
        val name = "Scan_${System.currentTimeMillis()}.jpg"
        repository.enqueueUpload(uri, _uiState.value.currentFolderId, overrideFileName = name) { created ->
            _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
            ensureSignedUrl(created)
            showMessage("Document scan uploaded")
        }
    }

    fun downloadOffline(file: CloudFile) {
        repository.enqueueDownload(file, saveOffline = true) {
            _uiState.update { s ->
                s.copy(files = s.files.map { if (it.id == file.id) it.copy(isOffline = true) else it })
            }
            showMessage("\"${file.name}\" saved for offline access")
        }
        showMessage("Downloading \"${file.name}\"...")
    }

    fun downloadFileToDevice(file: CloudFile) {
        repository.enqueueDownload(file, saveOffline = false) { downloaded ->
            showMessage("Downloaded \"${file.name}\" (${downloaded.name})")
        }
        showMessage("Downloading \"${file.name}\"...")
    }

    fun downloadFilesBatch(files: List<CloudFile>) {
        if (files.isEmpty()) return
        files.forEach { file ->
            repository.enqueueDownload(file, saveOffline = true) {
                _uiState.update { s ->
                    s.copy(files = s.files.map { if (it.id == file.id) it.copy(isOffline = true) else it })
                }
            }
        }
        showMessage(
            if (files.size == 1) "Downloading \"${files.first().name}\"..."
            else "Downloading ${files.size} items..."
        )
    }

    fun resolveOpenWithTarget(file: CloudFile, onReady: (File?, String?) -> Unit) {
        viewModelScope.launch {
            val offlineFile = repository.offlineFileManager.getOfflineFile(file.id, file.name)
            if (offlineFile.exists() && offlineFile.length() > 0L) {
                onReady(offlineFile, null)
                return@launch
            }
            val cachedUrl = _uiState.value.signedUrls[file.id]
            if (!cachedUrl.isNullOrBlank()) {
                onReady(null, cachedUrl)
                return@launch
            }
            repository.getSignedUrl(file, 3600).fold(
                onSuccess = { url ->
                    _uiState.update { s -> s.copy(signedUrls = s.signedUrls + (file.id to url)) }
                    onReady(null, url)
                },
                onFailure = {
                    showMessage(it.message ?: "Unable to prepare file for external app")
                }
            )
        }
    }

    fun removeOffline(file: CloudFile) {
        viewModelScope.launch {
            repository.setFileOfflineFlag(file, false).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Removed from Offline files")
                },
                onFailure = { showMessage(it.message ?: "Action failed") }
            )
        }
    }

    fun openPreview(file: CloudFile) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(previewFile = file, previewSignedUrl = it.signedUrls[file.id], previewLocalFile = null)
            }
            repository.markFileOpened(file.id).onSuccess { updated ->
                _uiState.update { s ->
                    s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                }
            }
            val offlineFile = repository.offlineFileManager.getOfflineFile(file.id, file.name)
            if (offlineFile.exists() && offlineFile.length() > 0L) {
                _uiState.update { it.copy(previewLocalFile = offlineFile) }
            }
            repository.getSignedUrl(file, 3600).onSuccess { url ->
                _uiState.update { s ->
                    s.copy(
                        signedUrls = s.signedUrls + (file.id to url),
                        previewSignedUrl = url
                    )
                }
            }
        }
    }

    fun closePreview() {
        _uiState.update { it.copy(previewFile = null, previewSignedUrl = null, previewLocalFile = null) }
    }

    fun renameFile(file: CloudFile, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameFile(file.id, newName).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Renamed to \"${updated.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Rename failed") }
            )
        }
    }

    fun moveFile(file: CloudFile, targetFolderId: String?) {
        viewModelScope.launch {
            repository.moveFile(file.id, targetFolderId).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Moved \"${file.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Move failed") }
            )
        }
    }

    fun moveFiles(files: List<CloudFile>, targetFolderId: String?) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            var movedCount = 0
            files.forEach { file ->
                repository.moveFile(file.id, targetFolderId).onSuccess { updated ->
                    movedCount++
                    _uiState.update { s ->
                        s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                    }
                }
            }
            if (movedCount > 0) {
                showMessage("Moved $movedCount item${if (movedCount == 1) "" else "s"}")
            } else {
                showMessage("Unable to move selected items")
            }
        }
    }

    fun copyFile(file: CloudFile, targetFolderId: String?) {
        viewModelScope.launch {
            repository.copyFile(file, targetFolderId).fold(
                onSuccess = { created ->
                    _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
                    if (created.category == "image" || created.category == "video") {
                        ensureSignedUrl(created)
                    }
                    showMessage("Copied as \"${created.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Copy failed") }
            )
        }
    }

    fun copyFiles(files: List<CloudFile>, targetFolderId: String?) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            var copiedCount = 0
            files.forEach { file ->
                repository.copyFile(file, targetFolderId).onSuccess { created ->
                    copiedCount++
                    _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
                    if (created.category == "image" || created.category == "video") {
                        ensureSignedUrl(created)
                    }
                }
            }
            if (copiedCount > 0) {
                showMessage("Copied $copiedCount item${if (copiedCount == 1) "" else "s"}")
            } else {
                showMessage("Unable to copy selected items")
            }
        }
    }

    fun setFilesOffline(files: List<CloudFile>, makeOffline: Boolean) {
        if (files.isEmpty()) return
        if (makeOffline) {
            downloadFilesBatch(files)
            return
        }
        viewModelScope.launch {
            var removedCount = 0
            files.forEach { file ->
                if (file.isOffline) {
                    repository.setFileOfflineFlag(file, false).onSuccess { updated ->
                        removedCount++
                        _uiState.update { s ->
                            s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                        }
                    }
                }
            }
            showMessage("Removed $removedCount item${if (removedCount == 1) "" else "s"} from Offline files")
        }
    }

    fun toggleFileFavourite(file: CloudFile) {
        viewModelScope.launch {
            repository.toggleFileFavourite(file).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                    }
                },
                onFailure = { showMessage(it.message ?: "Action failed") }
            )
        }
    }

    fun setFilesFavourite(files: List<CloudFile>, makeFavourite: Boolean) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            var updatedCount = 0
            files.forEach { file ->
                if (file.isFavourite != makeFavourite) {
                    repository.setFileFavourite(file, makeFavourite).onSuccess { updated ->
                        updatedCount++
                        _uiState.update { s ->
                            s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                        }
                    }
                } else {
                    updatedCount++
                }
            }
            showMessage(
                if (makeFavourite) "Added $updatedCount item${if (updatedCount == 1) "" else "s"} to Favourites"
                else "Removed $updatedCount item${if (updatedCount == 1) "" else "s"} from Favourites"
            )
        }
    }

    fun setFileLabels(fileIds: Collection<String>, label: String?) {
        if (fileIds.isEmpty()) return
        viewModelScope.launch {
            repository.setFileLabels(fileIds, label)
            val trimmed = label?.trim().orEmpty()
            showMessage(
                if (trimmed.isBlank()) "Label removed"
                else "Labeled as \"$trimmed\""
            )
        }
    }

    fun trashFile(file: CloudFile) {
        viewModelScope.launch {
            repository.trashFile(file.id).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(
                            files = s.files.map { if (it.id == updated.id) updated else it },
                            previewFile = if (s.previewFile?.id == updated.id) null else s.previewFile
                        )
                    }
                    showMessage("Moved \"${file.name}\" to Rubbish bin")
                },
                onFailure = { showMessage(it.message ?: "Move to bin failed") }
            )
        }
    }

    fun trashFiles(files: List<CloudFile>) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            val results = coroutineScope {
                files.map { file ->
                    async { file.id to repository.trashFile(file.id) }
                }.awaitAll()
            }
            val updatedById = results.mapNotNull { (_, res) -> res.getOrNull() }.associateBy { it.id }
            val firstError = results.firstOrNull { it.second.isFailure }?.second?.exceptionOrNull()
            if (updatedById.isNotEmpty()) {
                _uiState.update { s ->
                    s.copy(
                        files = s.files.map { updatedById[it.id] ?: it },
                        previewFile = if (s.previewFile?.id in updatedById) null else s.previewFile
                    )
                }
            }
            when {
                updatedById.size == files.size -> {
                    showMessage("Moved ${updatedById.size} item${if (updatedById.size == 1) "" else "s"} to Rubbish bin")
                }
                updatedById.isNotEmpty() -> {
                    showMessage("Moved ${updatedById.size} of ${files.size} items (${firstError?.message ?: "some failed"})")
                }
                else -> {
                    showMessage(firstError?.message ?: "Unable to move selected items to Rubbish bin")
                }
            }
        }
    }

    fun restoreFile(file: CloudFile) {
        viewModelScope.launch {
            repository.restoreFile(file.id).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Restored \"${file.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Restore failed") }
            )
        }
    }

    fun deleteFileForever(file: CloudFile) {
        viewModelScope.launch {
            repository.deleteFileForever(file).fold(
                onSuccess = {
                    _uiState.update { s ->
                        s.copy(
                            files = s.files.filterNot { it.id == file.id },
                            albumItems = s.albumItems.filterNot { it.fileId == file.id },
                            sharedLinks = s.sharedLinks.filterNot { it.fileId == file.id },
                            signedUrls = s.signedUrls - file.id,
                            previewFile = if (s.previewFile?.id == file.id) null else s.previewFile
                        )
                    }
                    showMessage("Permanently deleted \"${file.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Delete failed") }
            )
        }
    }

    fun emptyRubbishBin() {
        viewModelScope.launch {
            val state = _uiState.value
            val trashedFolders = state.trashedFolders
            val trashedFolderIds = collectDescendantFolderIds(trashedFolders.map { it.id }, state.folders)
            val filesToDelete = state.files.filter {
                it.isTrashed || it.folderId in trashedFolderIds
            }.distinctBy { it.id }

            if (filesToDelete.isEmpty() && trashedFolderIds.isEmpty()) return@launch

            val fileResults = coroutineScope {
                filesToDelete.map { file ->
                    async { file.id to repository.deleteFileForever(file) }
                }.awaitAll()
            }
            val deletedFileIds = fileResults.filter { it.second.isSuccess }.map { it.first }.toSet()
            var firstError = fileResults.firstOrNull { it.second.isFailure }?.second?.exceptionOrNull()

            if (deletedFileIds.isNotEmpty()) {
                _uiState.update { s ->
                    s.copy(
                        files = s.files.filterNot { it.id in deletedFileIds },
                        albumItems = s.albumItems.filterNot { it.fileId in deletedFileIds },
                        sharedLinks = s.sharedLinks.filterNot { it.fileId in deletedFileIds },
                        signedUrls = s.signedUrls - deletedFileIds
                    )
                }
            }

            // Only delete folders whose descendant subtree has no remaining undeleted files
            val folderById = state.folders.associateBy { it.id }
            val remainingFiles = _uiState.value.files
            val safeFolderIds = trashedFolderIds.filter { folderId ->
                val subtreeIds = collectDescendantFolderIds(listOf(folderId), state.folders)
                remainingFiles.none { it.folderId in subtreeIds }
            }.sortedByDescending { folderDepth(it, folderById) }

            val deletedFolderIds = linkedSetOf<String>()
            for (folderId in safeFolderIds) {
                val res = repository.deleteFolderForever(folderId)
                if (res.isSuccess) {
                    deletedFolderIds.add(folderId)
                } else if (firstError == null) {
                    firstError = res.exceptionOrNull()
                }
            }

            if (deletedFolderIds.isNotEmpty()) {
                _uiState.update { s ->
                    s.copy(
                        folders = s.folders.filterNot { it.id in deletedFolderIds },
                        sharedLinks = s.sharedLinks.filterNot { it.folderId in deletedFolderIds }
                    )
                }
            }

            if (firstError == null) {
                showMessage("Rubbish bin emptied")
            } else {
                showMessage(firstError.message ?: "Unable to permanently delete some items")
            }
        }
    }

    fun shareFile(file: CloudFile, onLinkReady: (SharedLink) -> Unit) {
        viewModelScope.launch {
            repository.createShareLinkForFile(file, expiresInDays = 7).fold(
                onSuccess = { link ->
                    _uiState.update { s -> s.copy(sharedLinks = listOf(link) + s.sharedLinks) }
                    onLinkReady(link)
                },
                onFailure = { showMessage(it.message ?: "Unable to create share link") }
            )
        }
    }

    fun revokeShareLink(link: SharedLink) {
        viewModelScope.launch {
            repository.deleteSharedLink(link.id).fold(
                onSuccess = {
                    _uiState.update { s -> s.copy(sharedLinks = s.sharedLinks.filterNot { it.id == link.id }) }
                    showMessage("Shared link revoked")
                },
                onFailure = { showMessage(it.message ?: "Failed to revoke link") }
            )
        }
    }

    // Albums & Playlists
    fun createAlbum(name: String, kind: String = "album", initialFileId: String? = null) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createAlbum(name, kind).fold(
                onSuccess = { album ->
                    _uiState.update { s -> s.copy(albums = listOf(album) + s.albums) }
                    if (!initialFileId.isNullOrBlank()) {
                        repository.addFileToAlbum(album.id, initialFileId).fold(
                            onSuccess = { item ->
                                _uiState.update { s -> s.copy(albumItems = s.albumItems + item) }
                                showMessage("Created ${if (kind == "playlist") "playlist" else "album"} \"${album.name}\" and added item")
                            },
                            onFailure = {
                                showMessage("${if (kind == "playlist") "Playlist" else "Album"} \"${album.name}\" created")
                            }
                        )
                    } else {
                        showMessage("${if (kind == "playlist") "Playlist" else "Album"} \"${album.name}\" created")
                    }
                },
                onFailure = { showMessage(it.message ?: "Failed to create") }
            )
        }
    }

    fun addFileToAlbum(albumId: String, fileId: String) {
        viewModelScope.launch {
            repository.addFileToAlbum(albumId, fileId).fold(
                onSuccess = { item ->
                    _uiState.update { s -> s.copy(albumItems = s.albumItems + item) }
                    showMessage("Added to collection")
                },
                onFailure = { showMessage(it.message ?: "Already added or failed") }
            )
        }
    }

    fun addFilesToAlbum(albumId: String, files: List<CloudFile>) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            var addedCount = 0
            files.forEach { file ->
                repository.addFileToAlbum(albumId, file.id).onSuccess { item ->
                    addedCount++
                    _uiState.update { s -> s.copy(albumItems = s.albumItems + item) }
                }
            }
            showMessage(
                if (addedCount > 0) "Added $addedCount item${if (addedCount == 1) "" else "s"} to collection"
                else "Selected items are already in collection"
            )
        }
    }

    fun createAlbumWithFiles(name: String, kind: String = "album", files: List<CloudFile>) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createAlbum(name, kind).fold(
                onSuccess = { album ->
                    _uiState.update { s -> s.copy(albums = listOf(album) + s.albums) }
                    var addedCount = 0
                    files.forEach { file ->
                        repository.addFileToAlbum(album.id, file.id).onSuccess { item ->
                            addedCount++
                            _uiState.update { s -> s.copy(albumItems = s.albumItems + item) }
                        }
                    }
                    val label = if (kind == "playlist") "playlist" else "album"
                    showMessage("Created $label \"${album.name}\" with $addedCount item${if (addedCount == 1) "" else "s"}")
                },
                onFailure = { showMessage(it.message ?: "Failed to create") }
            )
        }
    }

    // Contacts
    fun addContact(name: String, email: String) {
        if (name.isBlank() || email.isBlank()) return
        viewModelScope.launch {
            repository.addContact(name, email).fold(
                onSuccess = { c ->
                    _uiState.update { s -> s.copy(contacts = s.contacts + c) }
                    showMessage("Contact added")
                },
                onFailure = { showMessage(it.message ?: "Failed to add contact") }
            )
        }
    }

    fun deleteContact(contact: ContactItem) {
        viewModelScope.launch {
            repository.deleteContact(contact.id).fold(
                onSuccess = {
                    _uiState.update { s -> s.copy(contacts = s.contacts.filterNot { it.id == contact.id }) }
                    showMessage("Contact removed")
                },
                onFailure = { showMessage(it.message ?: "Failed to remove contact") }
            )
        }
    }

    // Syncs
    fun addSyncConfig(
        localTreeUri: String,
        localFolderName: String,
        remoteFolder: CloudFolder?
    ) {
        viewModelScope.launch {
            repository.createSyncConfig(
                localTreeUri = localTreeUri,
                localFolderName = localFolderName,
                remoteFolderId = remoteFolder?.id,
                remoteFolderName = remoteFolder?.name ?: "Cloud drive"
            ).fold(
                onSuccess = { config ->
                    _uiState.update { s -> s.copy(syncConfigs = listOf(config) + s.syncConfigs) }
                    showMessage("Sync configured for \"$localFolderName\"")
                },
                onFailure = { showMessage(it.message ?: "Failed to save sync") }
            )
        }
    }

    fun runSyncNow(sync: SyncConfig) {
        viewModelScope.launch {
            val remoteFiles = _uiState.value.activeFiles.filter { it.folderId == sync.remoteFolderId }
            showMessage("Scanning \"${sync.localFolderName}\" for new files...")
            repository.runSyncNow(sync, remoteFiles) {
                refreshAll()
            }.onFailure {
                showMessage(it.message ?: "Sync failed")
            }
        }
    }

    fun toggleSync(sync: SyncConfig) {
        viewModelScope.launch {
            repository.toggleSyncEnabled(sync).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(syncConfigs = s.syncConfigs.map { if (it.id == updated.id) updated else it })
                    }
                },
                onFailure = { showMessage(it.message ?: "Failed to update sync") }
            )
        }
    }

    fun deleteSync(sync: SyncConfig) {
        viewModelScope.launch {
            repository.deleteSyncConfig(sync.id).fold(
                onSuccess = {
                    _uiState.update { s -> s.copy(syncConfigs = s.syncConfigs.filterNot { it.id == sync.id }) }
                    showMessage("Sync removed")
                },
                onFailure = { showMessage(it.message ?: "Delete failed") }
            )
        }
    }

    fun updateDisplayName(newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateProfileName(newName).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(profile = updated) }
                    showMessage("Profile updated")
                },
                onFailure = { showMessage(it.message ?: "Failed to update profile") }
            )
        }
    }

    fun retryTransfer(taskId: String) {
        repository.retryTransfer(
            taskId = taskId,
            onUploadSuccess = { created ->
                _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
            }
        )
    }

    fun cancelTransfer(taskId: String) = repository.cancelTransfer(taskId)
    fun clearCompletedTransfers() = repository.clearCompletedTransfers()

    fun clearPreviewCache() {
        repository.offlineFileManager.clearPreviewCache()
        _debrisCacheBytes.value = repository.offlineFileManager.totalDebrisCacheBytes()
        showMessage("Preview cache cleared")
    }

    fun setSyncConnectionType(type: String) {
        viewModelScope.launch { repository.setSyncConnectionType(type) }
    }

    fun setSyncBatteryUsage(mode: String) {
        viewModelScope.launch { repository.setSyncBatteryUsage(mode) }
    }

    fun setSyncPauseOnBatterySaver(pause: Boolean) {
        viewModelScope.launch { repository.setSyncPauseOnBatterySaver(pause) }
    }

    fun refreshDebrisCacheSize() {
        _debrisCacheBytes.value = repository.offlineFileManager.totalDebrisCacheBytes()
    }

    fun clearDebrisCache() {
        repository.offlineFileManager.clearDebrisCache()
        _debrisCacheBytes.value = repository.offlineFileManager.totalDebrisCacheBytes()
        showMessage("Local .debris cache cleared")
    }

    fun setChatNotifications(enabled: Boolean) {
        viewModelScope.launch { repository.setChatNotifications(enabled) }
    }

    fun setChatStatus(status: String) {
        viewModelScope.launch { repository.setChatStatus(status) }
    }

    fun setChatAutoAway(enabled: Boolean) {
        viewModelScope.launch { repository.setChatAutoAway(enabled) }
    }

    fun setChatAutoAwayDelay(delay: String) {
        viewModelScope.launch { repository.setChatAutoAwayDelay(delay) }
    }

    fun setChatStatusPersistence(enabled: Boolean) {
        viewModelScope.launch { repository.setChatStatusPersistence(enabled) }
    }

    fun setChatShowLastSeen(enabled: Boolean) {
        viewModelScope.launch { repository.setChatShowLastSeen(enabled) }
    }

    fun setChatImageQuality(quality: String) {
        viewModelScope.launch { repository.setChatImageQuality(quality) }
    }

    fun setChatVideoQuality(quality: String) {
        viewModelScope.launch { repository.setChatVideoQuality(quality) }
    }

    fun setChatLinkPreviews(enabled: Boolean) {
        viewModelScope.launch { repository.setChatLinkPreviews(enabled) }
    }

    fun refreshProfile() {
        if (_authState.value !is AuthUiState.Authenticated) return
        viewModelScope.launch {
            val loadedProfile = repository.fetchProfile().getOrNull() ?: return@launch
            val resolvedAvatar = repository.resolveAvatarSignedUrl(loadedProfile.avatarPath)
            val previousUrl = _uiState.value.avatarSignedUrl
            val previousPath = _uiState.value.profile?.avatarPath
            val nextUrl = when {
                loadedProfile.avatarPath.isNullOrBlank() -> null
                resolvedAvatar != null -> resolvedAvatar
                loadedProfile.avatarPath == previousPath -> previousUrl
                else -> null
            }
            if (previousUrl != null && (nextUrl != previousUrl || loadedProfile.avatarPath != previousPath)) {
                invalidateAvatarImageCache(previousUrl)
            }
            _uiState.update { state ->
                state.copy(
                    profile = loadedProfile,
                    avatarSignedUrl = nextUrl
                )
            }
        }
    }

    fun uploadProfileAvatar(uri: Uri) {
        val uriKey = uri.toString()
        if (_uiState.value.isUpdatingAvatar && inFlightAvatarUri == uriKey) {
            return
        }
        inFlightAvatarUri = uriKey
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingAvatar = true) }
            showMessage("Updating profile image...")
            try {
                repository.uploadProfileAvatar(uri).fold(
                    onSuccess = { res ->
                        val previousUrl = _uiState.value.avatarSignedUrl
                        val resolvedNewUrl = res.signedUrl.ifBlank {
                            repository.resolveAvatarSignedUrl(res.profile.avatarPath).orEmpty()
                        }
                        invalidateAvatarImageCache(previousUrl)
                        _uiState.update {
                            it.copy(
                                profile = res.profile,
                                avatarSignedUrl = resolvedNewUrl.ifBlank { null }
                            )
                        }
                        if (!res.cleanupWarning.isNullOrBlank()) {
                            showMessage(res.cleanupWarning)
                        } else {
                            showMessage("Profile image updated")
                        }
                    },
                    onFailure = { err ->
                        showMessage(err.message ?: "Failed to update profile image")
                    }
                )
            } finally {
                if (inFlightAvatarUri == uriKey) {
                    inFlightAvatarUri = null
                }
                _uiState.update { it.copy(isUpdatingAvatar = false) }
            }
        }
    }

    private fun invalidateAvatarImageCache(previousUrl: String?) {
        if (previousUrl.isNullOrBlank()) return
        runCatching {
            val loader = Coil.imageLoader(getApplication())
            loader.memoryCache?.remove(MemoryCache.Key(previousUrl))
            @Suppress("OPT_IN_USAGE")
            loader.diskCache?.remove(previousUrl)
        }
    }

    fun updateEmailAddress(newEmail: String) {
        val trimmed = newEmail.trim()
        if (!trimmed.contains("@") || !trimmed.contains(".")) {
            showMessage("Enter a valid email address")
            return
        }
        viewModelScope.launch {
            repository.updateEmailAddress(trimmed).fold(
                onSuccess = { email ->
                    showMessage("Confirmation sent to $email. Confirm via email to complete the change.")
                },
                onFailure = { showMessage(it.message ?: "Unable to update email address") }
            )
        }
    }

    fun recordAchievementInvite() {
        viewModelScope.launch {
            repository.incrementAchievementInvite()
            showMessage("Invitation shared (+5 GB reward tracked)")
        }
    }

    fun startVpnTrialReward() {
        viewModelScope.launch {
            repository.startVpnTrialReward()
            showMessage("Kadam VPN trial activated (+5 GB reward)")
        }
    }

    fun startPassTrialReward() {
        viewModelScope.launch {
            repository.startPassTrialReward()
            showMessage("Kadam Pass trial activated (+5 GB reward)")
        }
    }

    fun sendChatMessage(threadId: String, title: String, contactEmail: String?, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendChatMessage(threadId, title, contactEmail, text.trim())
        }
    }

    fun startContactChat(contact: ContactItem) {
        viewModelScope.launch {
            repository.ensureChatThread("contact_${contact.id}", contact.contactName, contact.contactEmail)
        }
    }

    fun clearChatThread(threadId: String) {
        viewModelScope.launch {
            repository.clearChatThread(threadId)
            showMessage("Conversation history cleared")
        }
    }

    fun shareMultipleFiles(files: List<CloudFile>, onLinksReady: (List<SharedLink>) -> Unit) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            val links = mutableListOf<SharedLink>()
            files.forEach { file ->
                repository.createShareLinkForFile(file, expiresInDays = 7).onSuccess { link ->
                    links.add(link)
                }
            }
            if (links.isNotEmpty()) {
                _uiState.update { s -> s.copy(sharedLinks = links + s.sharedLinks) }
                onLinksReady(links)
            } else {
                showMessage("Unable to prepare share link")
            }
        }
    }

    fun sendFilesToChat(
        threadId: String,
        title: String,
        contactEmail: String?,
        files: List<CloudFile>,
        note: String = ""
    ) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            val lines = mutableListOf<String>()
            if (note.isNotBlank()) {
                lines.add(note.trim())
            }
            files.forEach { file ->
                val url = repository.getSignedUrl(file, 86400).getOrNull()
                if (!url.isNullOrBlank()) {
                    lines.add("📎 ${file.name}\n$url")
                } else {
                    lines.add("📎 ${file.name}")
                }
            }
            repository.sendChatMessage(threadId, title, contactEmail, lines.joinToString("\n\n"))
            showMessage("Sent ${files.size} item${if (files.size == 1) "" else "s"} to $title")
        }
    }

    fun setHomeShortcutsVisible(visible: Boolean) {
        viewModelScope.launch { repository.setHomeShortcutsVisible(visible) }
    }

    fun setHomeMyAccountVisible(visible: Boolean) {
        viewModelScope.launch { repository.setHomeMyAccountVisible(visible) }
    }

    fun setHomeSectionVisible(section: HomeSectionType, visible: Boolean) {
        viewModelScope.launch {
            when (section) {
                HomeSectionType.RECENTS -> repository.setHideRecentActivity(!visible)
                HomeSectionType.CONTINUE -> repository.setHomeContinueVisible(visible)
                HomeSectionType.DO_MORE -> repository.setHomeDoMoreVisible(visible)
                HomeSectionType.VIEWED_LINKS -> repository.setHomeViewedLinksVisible(visible)
            }
        }
    }

    fun setHomeSectionOrder(order: List<HomeSectionType>) {
        viewModelScope.launch { repository.setHomeSectionOrder(order) }
    }

    fun resetHomeCustomization() {
        viewModelScope.launch {
            repository.resetHomeCustomization()
            showMessage("Home layout reset to default")
        }
    }

    fun recordViewedLink(title: String, url: String) {
        viewModelScope.launch { repository.recordViewedLink(title, url) }
    }

    fun createNewTextFile(rawFileName: String, content: String, targetFolderId: String? = _uiState.value.currentFolderId) {
        val trimmedName = rawFileName.trim().ifBlank { "Untitled_${System.currentTimeMillis()}.txt" }
        val finalName = if (trimmedName.contains('.')) trimmedName else "$trimmedName.txt"
        val cacheDir = File(getApplication<Application>().cacheDir, "text_uploads").apply { mkdirs() }
        val tempFile = File(cacheDir, "${System.currentTimeMillis()}_$finalName")
        tempFile.writeText(content, Charsets.UTF_8)
        repository.enqueueUpload(
            uri = Uri.fromFile(tempFile),
            targetFolderId = targetFolderId,
            overrideFileName = finalName
        ) { created ->
            _uiState.update { s -> s.copy(files = listOf(created) + s.files) }
            tempFile.delete()
            showMessage("\"$finalName\" created in Kadam Cloud")
        }
        showMessage("Creating \"$finalName\"...")
    }

    fun uploadFolderTree(
        treeUri: Uri,
        folderName: String,
        targetParentFolderId: String? = _uiState.value.currentFolderId
    ) {
        viewModelScope.launch {
            showMessage("Preparing folder \"$folderName\"...")
            repository.uploadFolderTree(
                treeUri = treeUri,
                rootFolderName = folderName,
                targetParentFolderId = targetParentFolderId,
                onFolderCreated = { createdFolder ->
                    _uiState.update { s ->
                        if (s.folders.any { it.id == createdFolder.id }) s
                        else s.copy(folders = s.folders + createdFolder)
                    }
                },
                onFileUploaded = { createdFile ->
                    _uiState.update { s -> s.copy(files = listOf(createdFile) + s.files) }
                    if (createdFile.category == "image" || createdFile.category == "video") {
                        ensureSignedUrl(createdFile)
                    }
                }
            ).fold(
                onSuccess = { count ->
                    showMessage(
                        if (count == 0) "Folder \"$folderName\" created"
                        else "Uploading $count item${if (count == 1) "" else "s"} from \"$folderName\""
                    )
                },
                onFailure = { err ->
                    showMessage(err.message ?: "Unable to upload folder")
                }
            )
        }
    }

    fun addNewBackup(localTreeUri: String, localFolderName: String) {
        viewModelScope.launch {
            val activeFolders = _uiState.value.activeFolders
            val backupsRoot = activeFolders.firstOrNull {
                it.parentId == null && it.name.equals("Backups", ignoreCase = true)
            } ?: repository.createFolder("Backups", null).getOrNull()?.also { folder ->
                _uiState.update { s -> s.copy(folders = s.folders + folder) }
            }
            val remoteTarget = backupsRoot ?: activeFolders.firstOrNull { it.id == _uiState.value.currentFolderId }
            repository.createSyncConfig(
                localTreeUri = localTreeUri,
                localFolderName = "$localFolderName (Backup)",
                remoteFolderId = remoteTarget?.id,
                remoteFolderName = remoteTarget?.name ?: "Backups"
            ).fold(
                onSuccess = { config ->
                    _uiState.update { s -> s.copy(syncConfigs = listOf(config) + s.syncConfigs) }
                    showMessage("Backup set up for \"$localFolderName\"")
                    val remoteFiles = _uiState.value.activeFiles.filter { it.folderId == config.remoteFolderId }
                    repository.runSyncNow(config, remoteFiles) { refreshAll() }
                },
                onFailure = { showMessage(it.message ?: "Failed to set up backup") }
            )
        }
    }

    fun startNewChat(title: String, email: String?) {
        val cleanTitle = title.trim()
        val cleanEmail = email?.trim()?.takeIf { it.isNotBlank() }
        if (cleanTitle.isBlank() && cleanEmail == null) return
        val resolvedTitle = cleanTitle.ifBlank { cleanEmail!!.substringBefore('@') }
        val threadId = "chat_${resolvedTitle.lowercase().replace(Regex("[^a-z0-9]"), "_")}_${System.currentTimeMillis()}"
        viewModelScope.launch {
            repository.ensureChatThread(threadId, resolvedTitle, cleanEmail)
            showMessage("Chat started with $resolvedTitle")
        }
    }
}
