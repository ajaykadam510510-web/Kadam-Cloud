package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AlbumItem
import com.example.data.model.AuthSession
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.MediaAlbum
import com.example.data.model.MediaTimelineGrouping
import com.example.data.model.SharedLink
import com.example.data.model.SortDirection
import com.example.data.model.SortField
import com.example.data.model.StorageBreakdown
import com.example.data.model.SyncConfig
import com.example.data.model.TransferTask
import com.example.data.model.UserProfile
import com.example.data.remote.SupabaseConfig
import com.example.data.repository.KadamCloudRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val previewLocalFile: File? = null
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

    val transfers: StateFlow<List<TransferTask>> = repository.transfers

    val cameraUploadsEnabled: StateFlow<Boolean> = repository.cameraUploadsEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideCameraBanner: StateFlow<Boolean> = repository.hideCameraBannerFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideSyncBanner: StateFlow<Boolean> = repository.hideSyncBannerFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isGridMode: StateFlow<Boolean> = repository.gridModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    init {
        viewModelScope.launch {
            repository.sessionFlow.collectLatest { session ->
                if (session == null) {
                    _authState.value = AuthUiState.Unauthenticated
                    _uiState.value = KadamCloudUiState()
                } else {
                    _authState.value = AuthUiState.Authenticated(session)
                    refreshAll()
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

            _uiState.update { state ->
                state.copy(
                    profile = profileRes.getOrNull() ?: state.profile,
                    folders = foldersRes.getOrNull() ?: state.folders,
                    files = filesRes.getOrNull() ?: state.files,
                    sharedLinks = links ?: state.sharedLinks,
                    albums = albums ?: state.albums,
                    albumItems = albumItems ?: state.albumItems,
                    contacts = contacts ?: state.contacts,
                    syncConfigs = syncs ?: state.syncConfigs,
                    isLoading = false,
                    snackbarMessage = firstError?.message ?: state.snackbarMessage
                )
            }

            // Preload signed URLs for media thumbnails
            val mediaFiles = (_uiState.value.activeFiles).filter { it.category == "image" || it.category == "video" }
            preloadSignedUrls(mediaFiles.take(30))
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

    fun enableCameraUploads(enabled: Boolean) {
        viewModelScope.launch {
            repository.setCameraUploadsEnabled(enabled)
            showMessage(if (enabled) "Camera uploads enabled" else "Camera uploads paused")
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

    fun trashFolder(folder: CloudFolder) {
        viewModelScope.launch {
            repository.trashFolder(folder.id).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(folders = s.folders.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Moved \"${folder.name}\" to Rubbish bin")
                },
                onFailure = { showMessage(it.message ?: "Move to bin failed") }
            )
        }
    }

    fun restoreFolder(folder: CloudFolder) {
        viewModelScope.launch {
            repository.restoreFolder(folder.id).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(folders = s.folders.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Restored \"${folder.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Restore failed") }
            )
        }
    }

    fun deleteFolderForever(folder: CloudFolder) {
        viewModelScope.launch {
            repository.deleteFolderForever(folder.id).fold(
                onSuccess = {
                    _uiState.update { s ->
                        s.copy(folders = s.folders.filterNot { it.id == folder.id })
                    }
                    showMessage("Deleted \"${folder.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Delete failed") }
            )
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

    fun trashFile(file: CloudFile) {
        viewModelScope.launch {
            repository.trashFile(file.id).fold(
                onSuccess = { updated ->
                    _uiState.update { s ->
                        s.copy(files = s.files.map { if (it.id == updated.id) updated else it })
                    }
                    showMessage("Moved \"${file.name}\" to Rubbish bin")
                },
                onFailure = { showMessage(it.message ?: "Move to bin failed") }
            )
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
                        s.copy(files = s.files.filterNot { it.id == file.id })
                    }
                    showMessage("Permanently deleted \"${file.name}\"")
                },
                onFailure = { showMessage(it.message ?: "Delete failed") }
            )
        }
    }

    fun emptyRubbishBin() {
        viewModelScope.launch {
            val trashedFiles = _uiState.value.trashedFiles
            val trashedFolders = _uiState.value.trashedFolders
            trashedFiles.forEach { repository.deleteFileForever(it) }
            trashedFolders.forEach { repository.deleteFolderForever(it.id) }
            _uiState.update { s ->
                s.copy(
                    files = s.files.filter { !it.isTrashed },
                    folders = s.folders.filter { !it.isTrashed }
                )
            }
            showMessage("Rubbish bin emptied")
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
    fun createAlbum(name: String, kind: String = "album") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createAlbum(name, kind).fold(
                onSuccess = { album ->
                    _uiState.update { s -> s.copy(albums = listOf(album) + s.albums) }
                    showMessage("${if (kind == "playlist") "Playlist" else "Album"} \"${album.name}\" created")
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
        showMessage("Preview cache cleared")
    }
}
