package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.local.OfflineFileManager
import com.example.data.local.SessionStore
import com.example.data.model.AchievementRewards
import com.example.data.model.AlbumItem
import com.example.data.model.AuthSession
import com.example.data.model.AvatarUpdateResult
import com.example.data.model.CameraUploadSettings
import com.example.data.model.ChatSettings
import com.example.data.model.ChatThread
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.HomeCustomizationSettings
import com.example.data.model.HomeSectionType
import com.example.data.model.MediaAlbum
import com.example.data.model.SharedLink
import com.example.data.model.StorageBreakdown
import com.example.data.model.SyncBackupSettings
import com.example.data.model.SyncConfig
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.data.model.TransferType
import com.example.data.model.UserProfile
import com.example.data.model.ViewedLinkRecord
import com.example.data.remote.StoragePathUtils
import com.example.data.remote.SupabaseApiClient
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseException
import com.example.util.FormatUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class KadamCloudRepository(
    private val context: Context,
    private val api: SupabaseApiClient = SupabaseApiClient(),
    private val sessionStore: SessionStore = SessionStore(context),
    val offlineFileManager: OfflineFileManager = OfflineFileManager(context),
    private val supabaseUrlProvider: () -> String = { SupabaseConfig.url }
) {
    private val transferScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()
    private val uploadSemaphore = Semaphore(permits = 3)
    private val inFlightCameraUris = java.util.Collections.synchronizedSet(HashSet<String>())
    private val avatarCoordinator = AvatarReplacementCoordinator(
        fetchProfile = { token, userId -> api.fetchProfile(token, userId) },
        getOrCreateProfile = { session -> api.getOrCreateProfile(session) },
        uploadObject = { token, path, mime, bytes, openStream ->
            api.uploadObject(
                accessToken = token,
                storagePath = path,
                mimeType = mime,
                totalBytes = bytes,
                openStream = openStream,
                onProgress = {},
                upsert = false
            )
        },
        updateProfileAvatar = { token, userId, path -> api.updateProfileAvatar(token, userId, path) },
        createSignedUrl = { token, path -> api.createSignedUrl(token, path, 3600) },
        deleteOwnedStorageObject = { token, userId, pathOrUrl ->
            api.deleteOwnedStorageObject(token, userId, pathOrUrl)
        },
        supabaseUrlProvider = supabaseUrlProvider
    )

    private val _transfers = MutableStateFlow<List<TransferTask>>(emptyList())
    val transfers: StateFlow<List<TransferTask>> = _transfers.asStateFlow()

    // Cache signed URLs briefly in memory for thumbnails & previews
    private val signedUrlCache = mutableMapOf<String, Pair<String, Long>>()

    val sessionFlow: Flow<AuthSession?> = sessionStore.sessionFlow
    val cameraUploadsEnabledFlow: Flow<Boolean> = sessionStore.cameraUploadsEnabledFlow
    val hideCameraBannerFlow: Flow<Boolean> = sessionStore.hideCameraBannerFlow
    val hideSyncBannerFlow: Flow<Boolean> = sessionStore.hideSyncBannerFlow
    val gridModeFlow: Flow<Boolean> = sessionStore.gridModeFlow
    val themeModeFlow: Flow<String> = sessionStore.themeModeFlow
    val hideRecentActivityFlow: Flow<Boolean> = sessionStore.hideRecentActivityFlow
    val gallerySubfoldersFlow: Flow<Boolean> = sessionStore.gallerySubfoldersFlow
    val audioBackgroundFlow: Flow<Boolean> = sessionStore.audioBackgroundFlow
    val passcodePinFlow: Flow<String?> = sessionStore.passcodePinFlow
    val cameraUploadSettingsFlow: Flow<CameraUploadSettings> = sessionStore.cameraUploadSettingsFlow
    val syncBackupSettingsFlow: Flow<SyncBackupSettings> = sessionStore.syncBackupSettingsFlow
    val chatSettingsFlow: Flow<ChatSettings> = sessionStore.chatSettingsFlow
    val lastSessionLabelFlow: Flow<String> = sessionStore.lastSessionLabelFlow
    val achievementRewardsFlow: Flow<AchievementRewards> = sessionStore.achievementRewardsFlow
    val chatThreadsFlow: Flow<List<ChatThread>> = sessionStore.chatThreadsFlow
    val fileLabelsFlow: Flow<Map<String, String>> = sessionStore.fileLabelsFlow
    val homeCustomizationFlow: Flow<HomeCustomizationSettings> = sessionStore.homeCustomizationFlow
    val viewedLinksFlow: Flow<List<ViewedLinkRecord>> = sessionStore.viewedLinksFlow

    suspend fun incrementAchievementInvite() = sessionStore.incrementAchievementInvite()
    suspend fun startVpnTrialReward() = sessionStore.startVpnTrialReward()
    suspend fun startPassTrialReward() = sessionStore.startPassTrialReward()
    suspend fun sendChatMessage(threadId: String, title: String, contactEmail: String?, text: String) =
        sessionStore.sendChatMessage(threadId, title, contactEmail, text)
    suspend fun ensureChatThread(threadId: String, title: String, contactEmail: String?) =
        sessionStore.ensureChatThread(threadId, title, contactEmail)
    suspend fun clearChatThread(threadId: String) = sessionStore.clearChatThread(threadId)
    suspend fun setFileLabels(fileIds: Collection<String>, label: String?) =
        sessionStore.setFileLabels(fileIds, label)
    suspend fun setHomeShortcutsVisible(visible: Boolean) = sessionStore.setHomeShortcutsVisible(visible)
    suspend fun setHomeMyAccountVisible(visible: Boolean) = sessionStore.setHomeMyAccountVisible(visible)
    suspend fun setHomeContinueVisible(visible: Boolean) = sessionStore.setHomeContinueVisible(visible)
    suspend fun setHomeDoMoreVisible(visible: Boolean) = sessionStore.setHomeDoMoreVisible(visible)
    suspend fun setHomeViewedLinksVisible(visible: Boolean) = sessionStore.setHomeViewedLinksVisible(visible)
    suspend fun setHomeSectionOrder(order: List<HomeSectionType>) = sessionStore.setHomeSectionOrder(order)
    suspend fun resetHomeCustomization() = sessionStore.resetHomeCustomization()
    suspend fun recordViewedLink(title: String, url: String) = sessionStore.recordViewedLink(title, url)

    suspend fun setCameraUploadsEnabled(enabled: Boolean) = sessionStore.setCameraUploadsEnabled(enabled)
    suspend fun setSyncConnectionType(type: String) = sessionStore.setSyncConnectionType(type)
    suspend fun setSyncBatteryUsage(mode: String) = sessionStore.setSyncBatteryUsage(mode)
    suspend fun setSyncPauseOnBatterySaver(pause: Boolean) = sessionStore.setSyncPauseOnBatterySaver(pause)
    suspend fun setChatNotifications(enabled: Boolean) = sessionStore.setChatNotifications(enabled)
    suspend fun setChatStatus(status: String) = sessionStore.setChatStatus(status)
    suspend fun setChatAutoAway(enabled: Boolean) = sessionStore.setChatAutoAway(enabled)
    suspend fun setChatAutoAwayDelay(delay: String) = sessionStore.setChatAutoAwayDelay(delay)
    suspend fun setChatStatusPersistence(enabled: Boolean) = sessionStore.setChatStatusPersistence(enabled)
    suspend fun setChatShowLastSeen(enabled: Boolean) = sessionStore.setChatShowLastSeen(enabled)
    suspend fun setChatImageQuality(quality: String) = sessionStore.setChatImageQuality(quality)
    suspend fun setChatVideoQuality(quality: String) = sessionStore.setChatVideoQuality(quality)
    suspend fun setChatLinkPreviews(enabled: Boolean) = sessionStore.setChatLinkPreviews(enabled)
    suspend fun setCameraHowToUpload(mode: String) = sessionStore.setCameraHowToUpload(mode)
    suspend fun setCameraChargingOnly(chargingOnly: Boolean) = sessionStore.setCameraChargingOnly(chargingOnly)
    suspend fun setCameraFileType(fileType: String) = sessionStore.setCameraFileType(fileType)
    suspend fun setCameraIncludeLocation(include: Boolean) = sessionStore.setCameraIncludeLocation(include)
    suspend fun setCameraVideoQuality(quality: String) = sessionStore.setCameraVideoQuality(quality)
    suspend fun setCameraKeepDeviceNames(keep: Boolean) = sessionStore.setCameraKeepDeviceNames(keep)
    suspend fun setCameraLocalFolder(uri: String?, pathLabel: String) = sessionStore.setCameraLocalFolder(uri, pathLabel)
    suspend fun setCameraRemoteFolder(folderId: String?, folderName: String) = sessionStore.setCameraRemoteFolder(folderId, folderName)
    suspend fun setCameraSecondaryFolder(uri: String?, label: String?) = sessionStore.setCameraSecondaryFolder(uri, label)
    suspend fun setHideCameraBanner(hide: Boolean) = sessionStore.setHideCameraBanner(hide)
    suspend fun setHideSyncBanner(hide: Boolean) = sessionStore.setHideSyncBanner(hide)
    suspend fun setGridMode(grid: Boolean) = sessionStore.setGridMode(grid)
    suspend fun setThemeMode(mode: String) = sessionStore.setThemeMode(mode)
    suspend fun setHideRecentActivity(hide: Boolean) = sessionStore.setHideRecentActivity(hide)
    suspend fun setGallerySubfolders(enabled: Boolean) = sessionStore.setGallerySubfolders(enabled)
    suspend fun setAudioBackground(enabled: Boolean) = sessionStore.setAudioBackground(enabled)
    suspend fun setPasscodePin(pin: String?) = sessionStore.setPasscodePin(pin)

    suspend fun updatePassword(newPassword: String): Result<Unit> = withValidSession {
        api.updatePassword(it.accessToken, newPassword)
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = api.sendPasswordReset(email)

    suspend fun deleteAllUserDataAndSignOut(files: List<CloudFile>, folders: List<CloudFolder>): Result<Unit> {
        val result = withValidSession { session ->
            files.forEach { file ->
                api.deleteStorageObject(session.accessToken, file.storagePath)
                offlineFileManager.removeOfflineFile(file.id, file.name)
                api.deleteFileMetadataForever(session.accessToken, file.id)
            }
            folders.forEach { folder ->
                api.deleteFolderForever(session.accessToken, folder.id)
            }
            Result.success(Unit)
        }
        offlineFileManager.clearPreviewCache()
        signOut()
        return result
    }

    suspend fun signIn(email: String, password: String): Result<AuthSession> {
        val result = api.signIn(email, password)
        result.onSuccess {
            sessionStore.saveSession(it)
            val timeStr = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
                .format(java.util.Date())
            sessionStore.recordSessionTimestamp("Today $timeStr")
        }
        return result
    }

    suspend fun signUp(email: String, password: String, fullName: String): Result<AuthSession?> {
        val result = api.signUp(email, password, fullName)
        result.onSuccess { session ->
            if (session != null) sessionStore.saveSession(session)
        }
        return result
    }

    suspend fun signOut() {
        val session = sessionStore.getSession()
        if (session != null) {
            api.signOut(session.accessToken)
        }
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        _transfers.value = emptyList()
        signedUrlCache.clear()
        sessionStore.clearSession()
    }

    private suspend fun <T> withValidSession(block: suspend (AuthSession) -> Result<T>): Result<T> {
        var session = sessionStore.getSession()
            ?: return Result.failure(SupabaseException(401, "Not signed in"))
        val nowSec = System.currentTimeMillis() / 1000L
        if (session.expiresAtEpochSec > 0 && nowSec >= session.expiresAtEpochSec - 60L && session.refreshToken.isNotBlank()) {
            val refreshed = api.refreshSession(session.refreshToken)
            if (refreshed.isSuccess) {
                session = refreshed.getOrThrow()
                sessionStore.saveSession(session)
            }
        }
        val firstAttempt = block(session)
        val err = firstAttempt.exceptionOrNull()
        if (err is SupabaseException && err.code == 401 && session.refreshToken.isNotBlank()) {
            val refreshed = api.refreshSession(session.refreshToken)
            if (refreshed.isSuccess) {
                val newSession = refreshed.getOrThrow()
                sessionStore.saveSession(newSession)
                return block(newSession)
            } else {
                sessionStore.clearSession()
            }
        }
        return firstAttempt
    }

    suspend fun fetchProfile(): Result<UserProfile> = withValidSession { api.getOrCreateProfile(it) }

    suspend fun updateProfileName(fullName: String): Result<UserProfile> = withValidSession { session ->
        api.updateProfileName(session.accessToken, session.userId, fullName).also { res ->
            res.onSuccess { updated ->
                sessionStore.saveSession(session.copy(fullName = updated.fullName))
            }
        }
    }

    suspend fun uploadProfileAvatar(uri: Uri): Result<AvatarUpdateResult> {
        val meta = readUriMetadata(uri, null)
        return avatarCoordinator.replaceAvatar(
            sessionProvider = { block -> withValidSession(block) },
            fileName = meta.name,
            mimeType = meta.mimeType,
            sizeBytes = meta.sizeBytes,
            openStream = { context.contentResolver.openInputStream(uri) }
        )
    }

    suspend fun resolveAvatarSignedUrl(avatarPath: String?): String? {
        if (avatarPath.isNullOrBlank()) return null
        val trimmed = avatarPath.trim()
        val isHttp = trimmed.startsWith("http://") || trimmed.startsWith("https://")
        if (isHttp && trimmed.contains("/storage/v1/object/sign/") && trimmed.contains("token=")) {
            return trimmed
        }
        val bucketPath = StoragePathUtils.extractBucketObjectPath(
            rawValue = trimmed,
            supabaseUrl = supabaseUrlProvider().trim().trimEnd('/'),
            bucket = SupabaseConfig.STORAGE_BUCKET
        )
        if (bucketPath != null) {
            return withValidSession { session ->
                api.createSignedUrl(session.accessToken, bucketPath, 3600)
            }.getOrNull()
        }
        if (isHttp) return trimmed
        return withValidSession { session ->
            api.createSignedUrl(session.accessToken, trimmed, 3600)
        }.getOrNull()
    }

    suspend fun updateEmailAddress(newEmail: String): Result<String> = withValidSession { session ->
        api.updateEmail(session.accessToken, newEmail)
    }

    suspend fun getOrCreateRecoveryKey(userId: String): String =
        sessionStore.getOrCreateRecoveryKey(userId)

    suspend fun fetchAllFolders(): Result<List<CloudFolder>> = withValidSession {
        api.fetchAllFolders(it.accessToken, it.userId)
    }

    suspend fun fetchAllFiles(): Result<List<CloudFile>> = withValidSession {
        api.fetchAllFiles(it.accessToken, it.userId)
    }

    suspend fun createFolder(name: String, parentId: String?): Result<CloudFolder> = withValidSession {
        api.createFolder(it.accessToken, it.userId, name, parentId)
    }

    suspend fun renameFolder(folderId: String, newName: String): Result<CloudFolder> = withValidSession {
        api.updateFolder(
            it.accessToken,
            folderId,
            mapOf("name" to newName.trim(), "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun toggleFolderFavourite(folder: CloudFolder): Result<CloudFolder> = withValidSession {
        api.updateFolder(
            it.accessToken,
            folder.id,
            mapOf("is_favourite" to !folder.isFavourite, "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun trashFolder(folderId: String): Result<CloudFolder> = withValidSession { session ->
        val now = FormatUtils.currentIsoUtc()
        val primary = api.updateFolder(
            session.accessToken,
            folderId,
            mapOf("is_trashed" to true, "trashed_at" to now, "updated_at" to now)
        )
        if (primary.isSuccess) return@withValidSession primary
        val err = primary.exceptionOrNull()
        if (err is SupabaseException && err.code == 400) {
            api.updateFolder(session.accessToken, folderId, mapOf("is_trashed" to true))
        } else {
            primary
        }
    }

    suspend fun restoreFolder(folderId: String): Result<CloudFolder> = withValidSession { session ->
        val now = FormatUtils.currentIsoUtc()
        val primary = api.updateFolder(
            session.accessToken,
            folderId,
            mapOf("is_trashed" to false, "trashed_at" to null, "updated_at" to now)
        )
        if (primary.isSuccess) return@withValidSession primary
        val err = primary.exceptionOrNull()
        if (err is SupabaseException && err.code == 400) {
            api.updateFolder(session.accessToken, folderId, mapOf("is_trashed" to false))
        } else {
            primary
        }
    }

    suspend fun deleteFolderForever(folderId: String): Result<Unit> = withValidSession {
        api.deleteFolderForever(it.accessToken, folderId)
    }

    suspend fun renameFile(fileId: String, newName: String): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            fileId,
            mapOf("name" to newName.trim(), "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun moveFile(fileId: String, targetFolderId: String?): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            fileId,
            mapOf("folder_id" to targetFolderId, "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun copyFile(file: CloudFile, targetFolderId: String?): Result<CloudFile> = withValidSession { session ->
        val destName = if (targetFolderId == file.folderId) {
            val dotIdx = file.name.lastIndexOf('.')
            if (dotIdx > 0) {
                "${file.name.substring(0, dotIdx)} (copy)${file.name.substring(dotIdx)}"
            } else {
                "${file.name} (copy)"
            }
        } else {
            file.name
        }
        val safeName = destName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destPath = "${session.userId}/${UUID.randomUUID()}_$safeName"
        val copyRes = api.copyStorageObject(session.accessToken, file.storagePath, destPath)
        if (copyRes.isFailure) {
            return@withValidSession Result.failure(copyRes.exceptionOrNull()!!)
        }
        val metaRes = api.insertFileMetadata(
            accessToken = session.accessToken,
            userId = session.userId,
            folderId = targetFolderId,
            name = destName,
            storagePath = destPath,
            mimeType = file.mimeType,
            sizeBytes = file.sizeBytes,
            category = file.category,
            durationSeconds = file.durationSeconds
        )
        if (metaRes.isFailure) {
            api.deleteStorageObject(session.accessToken, destPath)
        }
        metaRes
    }

    suspend fun toggleFileFavourite(file: CloudFile): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            file.id,
            mapOf("is_favourite" to !file.isFavourite, "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun setFileFavourite(file: CloudFile, isFavourite: Boolean): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            file.id,
            mapOf("is_favourite" to isFavourite, "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun markFileOpened(fileId: String): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            fileId,
            mapOf("last_opened_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun trashFile(fileId: String): Result<CloudFile> = withValidSession { session ->
        val now = FormatUtils.currentIsoUtc()
        val primary = api.updateFile(
            session.accessToken,
            fileId,
            mapOf("is_trashed" to true, "trashed_at" to now, "updated_at" to now)
        )
        if (primary.isSuccess) return@withValidSession primary
        val err = primary.exceptionOrNull()
        if (err is SupabaseException && err.code == 400) {
            api.updateFile(session.accessToken, fileId, mapOf("is_trashed" to true))
        } else {
            primary
        }
    }

    suspend fun restoreFile(fileId: String): Result<CloudFile> = withValidSession { session ->
        val now = FormatUtils.currentIsoUtc()
        val primary = api.updateFile(
            session.accessToken,
            fileId,
            mapOf("is_trashed" to false, "trashed_at" to null, "updated_at" to now)
        )
        if (primary.isSuccess) return@withValidSession primary
        val err = primary.exceptionOrNull()
        if (err is SupabaseException && err.code == 400) {
            api.updateFile(session.accessToken, fileId, mapOf("is_trashed" to false))
        } else {
            primary
        }
    }

    suspend fun deleteFileForever(file: CloudFile): Result<Unit> = withValidSession { session ->
        val storageRes = api.deleteStorageObject(session.accessToken, file.storagePath)
        if (storageRes.isFailure) {
            return@withValidSession Result.failure(
                storageRes.exceptionOrNull() ?: Exception("Failed to delete file from Supabase Storage")
            )
        }
        val metaRes = api.deleteFileMetadataForever(session.accessToken, file.id)
        if (metaRes.isSuccess) {
            signedUrlCache.remove(file.id)
            offlineFileManager.removeOfflineFile(file.id, file.name)
            runCatching { offlineFileManager.getTempPreviewFile(file.id, file.name).delete() }
        }
        metaRes
    }

    suspend fun setFileOfflineFlag(file: CloudFile, isOffline: Boolean): Result<CloudFile> = withValidSession {
        if (!isOffline) {
            offlineFileManager.removeOfflineFile(file.id, file.name)
        }
        api.updateFile(
            it.accessToken,
            file.id,
            mapOf("is_offline" to isOffline, "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun getSignedUrl(file: CloudFile, expiresInSeconds: Int = 3600): Result<String> {
        val now = System.currentTimeMillis()
        val cached = signedUrlCache[file.id]
        if (cached != null && cached.second > now + 30_000L && expiresInSeconds <= 3600) {
            return Result.success(cached.first)
        }
        return withValidSession { session ->
            api.createSignedUrl(session.accessToken, file.storagePath, expiresInSeconds).onSuccess { url ->
                signedUrlCache[file.id] = url to (now + expiresInSeconds * 1000L)
            }
        }
    }

    suspend fun createShareLinkForFile(file: CloudFile, expiresInDays: Int = 7): Result<SharedLink> =
        withValidSession { session ->
            val signedRes = api.createSignedUrl(session.accessToken, file.storagePath, expiresInDays * 86400)
            if (signedRes.isFailure) return@withValidSession Result.failure(signedRes.exceptionOrNull()!!)
            val signedUrl = signedRes.getOrThrow()
            val token = UUID.randomUUID().toString().replace("-", "").take(16)
            api.createSharedLink(
                accessToken = session.accessToken,
                userId = session.userId,
                fileId = file.id,
                folderId = null,
                itemName = file.name,
                shareToken = token,
                signedUrl = signedUrl,
                expiresAtIso = FormatUtils.futureIsoUtc(expiresInDays)
            )
        }

    suspend fun fetchSharedLinks(): Result<List<SharedLink>> = withValidSession {
        api.fetchSharedLinks(it.accessToken, it.userId)
    }

    suspend fun deleteSharedLink(linkId: String): Result<Unit> = withValidSession {
        api.deleteSharedLink(it.accessToken, linkId)
    }

    suspend fun fetchAlbums(): Result<List<MediaAlbum>> = withValidSession {
        api.fetchAlbums(it.accessToken, it.userId)
    }

    suspend fun createAlbum(name: String, kind: String): Result<MediaAlbum> = withValidSession {
        api.createAlbum(it.accessToken, it.userId, name, kind)
    }

    suspend fun fetchAlbumItems(): Result<List<AlbumItem>> = withValidSession {
        api.fetchAlbumItems(it.accessToken, it.userId)
    }

    suspend fun addFileToAlbum(albumId: String, fileId: String): Result<AlbumItem> = withValidSession {
        api.addFileToAlbum(it.accessToken, it.userId, albumId, fileId)
    }

    suspend fun fetchContacts(): Result<List<ContactItem>> = withValidSession {
        api.fetchContacts(it.accessToken, it.userId)
    }

    suspend fun addContact(name: String, email: String): Result<ContactItem> = withValidSession {
        api.addContact(it.accessToken, it.userId, name, email)
    }

    suspend fun deleteContact(contactId: String): Result<Unit> = withValidSession {
        api.deleteContact(it.accessToken, contactId)
    }

    suspend fun fetchSyncConfigs(): Result<List<SyncConfig>> = withValidSession {
        api.fetchSyncConfigs(it.accessToken, it.userId)
    }

    suspend fun createSyncConfig(
        localTreeUri: String,
        localFolderName: String,
        remoteFolderId: String?,
        remoteFolderName: String
    ): Result<SyncConfig> = withValidSession {
        api.createSyncConfig(
            it.accessToken,
            it.userId,
            localTreeUri,
            localFolderName,
            remoteFolderId,
            remoteFolderName
        )
    }

    suspend fun toggleSyncEnabled(sync: SyncConfig): Result<SyncConfig> = withValidSession {
        api.updateSyncConfig(it.accessToken, sync.id, mapOf("enabled" to !sync.enabled))
    }

    suspend fun deleteSyncConfig(syncId: String): Result<Unit> = withValidSession {
        api.deleteSyncConfig(it.accessToken, syncId)
    }

    suspend fun runSyncNow(
        sync: SyncConfig,
        existingFilesInFolder: List<CloudFile>,
        onCompletedOne: () -> Unit
    ): Result<Int> {
        val syncSettings = sessionStore.syncBackupSettingsFlow.first()
        checkSyncBackupPauseReason(syncSettings)?.let { reason ->
            return Result.failure(IllegalStateException(reason))
        }
        val treeUri = Uri.parse(sync.localTreeUri)
        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return Result.failure(IllegalStateException("Cannot access local folder"))
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val existingNames = existingFilesInFolder.map { it.name }.toSet()
        val toUpload = mutableListOf<Pair<Uri, String>>()

        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val docId = if (idCol >= 0) cursor.getString(idCol) else null
                val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else ""
                if (!docId.isNullOrBlank() && !name.isNullOrBlank() && mime != DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (name !in existingNames) {
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        toUpload.add(fileUri to name)
                    }
                }
            }
        }

        var uploadedCount = 0
        for ((fileUri, name) in toUpload) {
            enqueueUpload(fileUri, sync.remoteFolderId, overrideFileName = name, onSuccess = {
                uploadedCount++
                onCompletedOne()
            })
        }
        withValidSession { session ->
            api.updateSyncConfig(session.accessToken, sync.id, mapOf("last_synced_at" to FormatUtils.currentIsoUtc()))
        }
        return Result.success(uploadedCount)
    }

    fun checkSyncBackupPauseReason(settings: SyncBackupSettings): String? {
        if (settings.connectionType == "Wi-Fi only") {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            val hasUnmeteredOrWifi = caps != null && (
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                )
            if (!hasUnmeteredOrWifi) {
                return "Sync paused: waiting for Wi-Fi connection."
            }
        }
        if (settings.pauseOnBatterySaver) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm?.isPowerSaveMode == true) {
                return "Sync paused while battery saver is on."
            }
        }
        if (settings.batteryUsage != "Sync always") {
            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
            val pct = if (level >= 0) (level * 100) / scale else 100
            if (settings.batteryUsage == "Only while charging" && !isCharging) {
                return "Sync paused until device is charging."
            }
            if (settings.batteryUsage == "Pause when battery is below 20%" && pct < 20) {
                return "Sync paused while battery is below 20%."
            }
        }
        return null
    }

    /**
     * Checks Wi-Fi-only and charging/battery >= 20% rules configured on the Camera uploads screen.
     * Returns null when uploads are permitted, or a user-facing pause reason otherwise.
     */
    fun checkCameraUploadPauseReason(settings: CameraUploadSettings): String? {
        if (settings.howToUpload == "Wi-Fi only") {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            val hasUnmeteredOrWifi = caps != null && (
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                )
            if (!hasUnmeteredOrWifi) {
                return "Camera uploads paused: waiting for Wi-Fi connection."
            }
        }
        if (settings.uploadOnlyWhileCharging) {
            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
            val pct = if (level >= 0) (level * 100) / scale else 100
            if (!isCharging) {
                return "Camera uploads paused until you start charging your device."
            }
            if (pct < 20) {
                return "Camera uploads paused while battery is below 20%."
            }
        }
        return null
    }

    suspend fun ensureCameraTargetFolder(
        settings: CameraUploadSettings,
        activeFolders: List<CloudFolder>
    ): Result<CloudFolder> {
        val byId = settings.remoteCameraFolderId?.let { id -> activeFolders.firstOrNull { it.id == id } }
        if (byId != null) return Result.success(byId)

        val desiredName = settings.remoteCameraFolderName.ifBlank { "Camera uploads" }
        val byName = activeFolders.firstOrNull { it.parentId == null && it.name.equals(desiredName, ignoreCase = true) }
        if (byName != null) {
            sessionStore.setCameraRemoteFolder(byName.id, byName.name)
            return Result.success(byName)
        }

        val created = createFolder(desiredName, null)
        created.onSuccess { folder ->
            sessionStore.setCameraRemoteFolder(folder.id, folder.name)
        }
        return created
    }

    suspend fun scanAndUploadCameraFolder(
        treeUriStr: String,
        targetFolderId: String,
        settings: CameraUploadSettings,
        existingFilesInFolder: List<CloudFile>,
        onUploadedOne: (CloudFile) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        val treeUri = Uri.parse(treeUriStr)
        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext Result.failure(IllegalStateException("Cannot access selected local folder"))

        val existingNames = existingFilesInFolder.map { it.name }.toSet()
        val uploadedUris = sessionStore.cameraUploadedUrisFlow.first()
        val allowVideos = settings.fileUploadType != "Photos only"
        val toUpload = mutableListOf<Pair<Uri, String>>()

        val queue = ArrayDeque<String>()
        val visitedDirs = HashSet<String>()
        queue.add(treeDocId)
        visitedDirs.add(treeDocId)

        var rootQueried = false
        while (queue.isNotEmpty()) {
            val currentDirDocId = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDirDocId)
            try {
                context.contentResolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    rootQueried = true
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol) else null
                        val rawName = if (nameCol >= 0) cursor.getString(nameCol) else null
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                        if (docId.isNullOrBlank() || rawName.isNullOrBlank()) continue
                        if (rawName.startsWith(".")) continue

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (visitedDirs.add(docId)) {
                                queue.add(docId)
                            }
                            continue
                        }

                        val category = FormatUtils.inferCategory(mime, rawName)
                        val matchesType = category == "image" || (allowVideos && category == "video")
                        if (!matchesType) continue

                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val fileUriStr = fileUri.toString()
                        if (fileUriStr in inFlightCameraUris) continue
                        if (settings.keepDeviceFileNames && rawName in existingNames) continue
                        if (!settings.keepDeviceFileNames && fileUriStr in uploadedUris) continue

                        val uploadName = if (settings.keepDeviceFileNames) {
                            rawName
                        } else {
                            val ext = rawName.substringAfterLast('.', if (category == "video") "mp4" else "jpg")
                            "KadamCam_${System.currentTimeMillis()}_${toUpload.size + 1}.$ext"
                        }
                        if (uploadName !in existingNames) {
                            toUpload.add(fileUri to uploadName)
                        }
                    }
                }
            } catch (sec: SecurityException) {
                if (!rootQueried) {
                    return@withContext Result.failure(
                        IllegalStateException("Permission lost for selected camera folder. Please select it again.")
                    )
                }
            } catch (e: Exception) {
                if (!rootQueried) {
                    return@withContext Result.failure(e)
                }
            }
        }

        toUpload.forEach { (fileUri, uploadName) ->
            val fileUriStr = fileUri.toString()
            inFlightCameraUris.add(fileUriStr)
            enqueueUpload(
                uri = fileUri,
                targetFolderId = targetFolderId,
                overrideFileName = uploadName,
                onFinished = { succeeded ->
                    inFlightCameraUris.remove(fileUriStr)
                    if (succeeded) {
                        transferScope.launch {
                            sessionStore.markCameraUriUploaded(fileUriStr)
                        }
                    }
                },
                onSuccess = onUploadedOne
            )
        }
        Result.success(toUpload.size)
    }

    suspend fun uploadFolderTree(
        treeUri: Uri,
        rootFolderName: String,
        targetParentFolderId: String?,
        onFolderCreated: (CloudFolder) -> Unit,
        onFileUploaded: (CloudFile) -> Unit
    ): Result<Int> {
        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return Result.failure(IllegalStateException("Cannot access selected folder"))
        val topFolder = createFolder(rootFolderName.ifBlank { "Uploaded folder" }, targetParentFolderId)
            .getOrElse { return Result.failure(it) }
        onFolderCreated(topFolder)

        var queuedCount = 0
        suspend fun walkDirectory(dirDocId: String, cloudParentId: String) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
            val subdirs = mutableListOf<Pair<String, String>>()
            val files = mutableListOf<Pair<Uri, String>>()
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val docId = if (idCol >= 0) cursor.getString(idCol) else null
                    val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                    if (docId.isNullOrBlank() || name.isNullOrBlank()) continue
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        subdirs.add(docId to name)
                    } else {
                        files.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, docId) to name)
                    }
                }
            }
            files.forEach { (fileUri, name) ->
                enqueueUpload(fileUri, cloudParentId, overrideFileName = name, onSuccess = onFileUploaded)
                queuedCount++
            }
            for ((subDocId, subName) in subdirs) {
                createFolder(subName, cloudParentId).onSuccess { subCloud ->
                    onFolderCreated(subCloud)
                    walkDirectory(subDocId, subCloud.id)
                }
            }
        }

        walkDirectory(treeDocId, topFolder.id)
        return Result.success(queuedCount)
    }

    // ========================================================================
    // Uploads & Downloads with Live Progress, Cancellation & Retry
    // ========================================================================

    fun enqueueUpload(
        uri: Uri,
        targetFolderId: String?,
        overrideFileName: String? = null,
        onFinished: (Boolean) -> Unit = {},
        onSuccess: (CloudFile) -> Unit = {}
    ): String {
        val meta = readUriMetadata(uri, overrideFileName)
        val taskId = UUID.randomUUID().toString()
        val task = TransferTask(
            id = taskId,
            fileName = meta.name,
            mimeType = meta.mimeType,
            totalBytes = meta.sizeBytes,
            transferredBytes = 0L,
            type = TransferType.UPLOAD,
            status = TransferStatus.QUEUED,
            sourceUri = uri.toString(),
            targetFolderId = targetFolderId
        )
        _transfers.update { listOf(task) + it }
        launchUploadJob(task, uri, meta, onFinished, onSuccess)
        return taskId
    }

    private fun launchUploadJob(
        task: TransferTask,
        uri: Uri,
        meta: UriMeta,
        onFinished: (Boolean) -> Unit = {},
        onSuccess: (CloudFile) -> Unit
    ) {
        val job = transferScope.launch {
            var succeeded = false
            try {
                uploadSemaphore.withPermit {
                    updateTransfer(task.id) { it.copy(status = TransferStatus.IN_PROGRESS, errorMessage = null, transferredBytes = 0L) }
                    val uploadResult = withValidSession { session ->
                        val safeName = meta.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                        val storagePath = "${session.userId}/${UUID.randomUUID()}_$safeName"
                        val uploadRes = api.uploadObject(
                            accessToken = session.accessToken,
                            storagePath = storagePath,
                            mimeType = meta.mimeType,
                            totalBytes = meta.sizeBytes,
                            openStream = { context.contentResolver.openInputStream(uri) },
                            onProgress = { written ->
                                updateTransfer(task.id) {
                                    it.copy(
                                        transferredBytes = written,
                                        totalBytes = maxOf(it.totalBytes, written)
                                    )
                                }
                            }
                        )
                        if (uploadRes.isFailure) {
                            return@withValidSession Result.failure<CloudFile>(uploadRes.exceptionOrNull()!!)
                        }
                        api.insertFileMetadata(
                            accessToken = session.accessToken,
                            userId = session.userId,
                            folderId = task.targetFolderId,
                            name = meta.name,
                            storagePath = storagePath,
                            mimeType = meta.mimeType,
                            sizeBytes = meta.sizeBytes,
                            category = FormatUtils.inferCategory(meta.mimeType, meta.name),
                            durationSeconds = meta.durationSeconds
                        )
                    }

                    uploadResult.fold(
                        onSuccess = { createdFile ->
                            succeeded = true
                            updateTransfer(task.id) {
                                it.copy(
                                    status = TransferStatus.COMPLETED,
                                    transferredBytes = it.totalBytes,
                                    targetFile = createdFile
                                )
                            }
                            onSuccess(createdFile)
                        },
                        onFailure = { err ->
                            updateTransfer(task.id) {
                                it.copy(
                                    status = TransferStatus.FAILED,
                                    errorMessage = err.message ?: "Upload failed"
                                )
                            }
                        }
                    )
                }
            } catch (_: CancellationException) {
                updateTransfer(task.id) { it.copy(status = TransferStatus.CANCELLED) }
            } catch (e: Exception) {
                updateTransfer(task.id) {
                    it.copy(status = TransferStatus.FAILED, errorMessage = e.message ?: "Upload failed")
                }
            } finally {
                activeJobs.remove(task.id)
                onFinished(succeeded)
            }
        }
        activeJobs[task.id] = job
    }

    fun enqueueDownload(
        file: CloudFile,
        saveOffline: Boolean = true,
        onDownloaded: (File) -> Unit = {}
    ): String {
        val taskId = UUID.randomUUID().toString()
        val task = TransferTask(
            id = taskId,
            fileName = file.name,
            mimeType = file.mimeType,
            totalBytes = file.sizeBytes,
            transferredBytes = 0L,
            type = TransferType.DOWNLOAD,
            status = TransferStatus.QUEUED,
            targetFile = file,
            saveOffline = saveOffline
        )
        _transfers.update { listOf(task) + it }
        launchDownloadJob(task, file, saveOffline, onDownloaded)
        return taskId
    }

    private fun launchDownloadJob(
        task: TransferTask,
        file: CloudFile,
        saveOffline: Boolean,
        onDownloaded: (File) -> Unit
    ) {
        val job = transferScope.launch {
            updateTransfer(task.id) { it.copy(status = TransferStatus.IN_PROGRESS, errorMessage = null, transferredBytes = 0L) }
            try {
                val dest = if (saveOffline) {
                    offlineFileManager.getOfflineFile(file.id, file.name)
                } else {
                    offlineFileManager.getTempPreviewFile(file.id, file.name)
                }
                val signedRes = getSignedUrl(file, 3600)
                if (signedRes.isFailure) {
                    throw signedRes.exceptionOrNull()!!
                }
                val dlRes = api.downloadFileViaSignedUrl(
                    signedUrl = signedRes.getOrThrow(),
                    destinationFile = dest,
                    expectedSize = file.sizeBytes,
                    onProgress = { downloaded, total ->
                        updateTransfer(task.id) {
                            it.copy(
                                transferredBytes = downloaded,
                                totalBytes = maxOf(total, downloaded)
                            )
                        }
                    }
                )
                dlRes.fold(
                    onSuccess = { downloadedFile ->
                        if (saveOffline) {
                            setFileOfflineFlag(file, true)
                        }
                        updateTransfer(task.id) {
                            it.copy(
                                status = TransferStatus.COMPLETED,
                                transferredBytes = maxOf(it.totalBytes, downloadedFile.length())
                            )
                        }
                        onDownloaded(downloadedFile)
                    },
                    onFailure = { err ->
                        updateTransfer(task.id) {
                            it.copy(status = TransferStatus.FAILED, errorMessage = err.message ?: "Download failed")
                        }
                    }
                )
            } catch (_: CancellationException) {
                updateTransfer(task.id) { it.copy(status = TransferStatus.CANCELLED) }
            } catch (e: Exception) {
                updateTransfer(task.id) {
                    it.copy(status = TransferStatus.FAILED, errorMessage = e.message ?: "Download failed")
                }
            } finally {
                activeJobs.remove(task.id)
            }
        }
        activeJobs[task.id] = job
    }

    fun retryTransfer(taskId: String, onUploadSuccess: (CloudFile) -> Unit = {}, onDownloadSuccess: (File) -> Unit = {}) {
        val task = _transfers.value.firstOrNull { it.id == taskId } ?: return
        when (task.type) {
            TransferType.UPLOAD -> {
                val uriStr = task.sourceUri ?: return
                val uri = Uri.parse(uriStr)
                val meta = readUriMetadata(uri, task.fileName)
                launchUploadJob(task, uri, meta, onSuccess = onUploadSuccess)
            }
            TransferType.DOWNLOAD -> {
                val file = task.targetFile ?: return
                launchDownloadJob(task, file, task.saveOffline, onDownloadSuccess)
            }
        }
    }

    fun cancelTransfer(taskId: String) {
        activeJobs[taskId]?.cancel()
        activeJobs.remove(taskId)
        updateTransfer(taskId) { it.copy(status = TransferStatus.CANCELLED) }
    }

    fun clearCompletedTransfers() {
        _transfers.update { list ->
            list.filter { it.status == TransferStatus.IN_PROGRESS || it.status == TransferStatus.QUEUED }
        }
    }

    private fun updateTransfer(id: String, transform: (TransferTask) -> TransferTask) {
        _transfers.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
    }

    fun computeStorageBreakdown(files: List<CloudFile>, quotaBytes: Long): StorageBreakdown {
        val active = files.filter { !it.isTrashed }
        val trashed = files.filter { it.isTrashed }
        val images = active.filter { it.category == "image" }.sumOf { it.sizeBytes }
        val videos = active.filter { it.category == "video" }.sumOf { it.sizeBytes }
        val audio = active.filter { it.category == "audio" }.sumOf { it.sizeBytes }
        val docs = active.filter { it.category == "document" }.sumOf { it.sizeBytes }
        val other = active.filter { it.category == "other" }.sumOf { it.sizeBytes }
        val trash = trashed.sumOf { it.sizeBytes }
        val total = images + videos + audio + docs + other + trash
        return StorageBreakdown(
            totalUsedBytes = total,
            quotaBytes = quotaBytes,
            imagesBytes = images,
            videosBytes = videos,
            audioBytes = audio,
            documentsBytes = docs,
            otherBytes = other,
            trashBytes = trash
        )
    }

    private data class UriMeta(
        val name: String,
        val mimeType: String,
        val sizeBytes: Long,
        val durationSeconds: Int?
    )

    private fun readUriMetadata(uri: Uri, overrideName: String?): UriMeta {
        var name = overrideName ?: "file_${System.currentTimeMillis()}"
        var size = 0L
        if (uri.scheme == "file") {
            uri.path?.let { path ->
                val f = File(path)
                if (overrideName == null) name = f.name
                if (f.exists()) size = f.length()
            }
        } else {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (overrideName == null && nameIdx >= 0) {
                        name = cursor.getString(nameIdx) ?: name
                    }
                    if (sizeIdx >= 0) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        val mime = context.contentResolver.getType(uri) ?: guessMimeFromName(name)
        var durationSec: Int? = null
        if (mime.startsWith("video/") || mime.startsWith("audio/")) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                if (durMs != null && durMs > 0) {
                    durationSec = (durMs / 1000L).toInt().coerceAtLeast(1)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }
        }
        return UriMeta(name, mime, size, durationSec)
    }

    private fun guessMimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            else -> "application/octet-stream"
        }
    }
}
