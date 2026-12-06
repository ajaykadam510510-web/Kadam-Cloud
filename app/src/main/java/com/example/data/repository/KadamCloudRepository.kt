package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.local.OfflineFileManager
import com.example.data.local.SessionStore
import com.example.data.model.AlbumItem
import com.example.data.model.AuthSession
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.MediaAlbum
import com.example.data.model.SharedLink
import com.example.data.model.StorageBreakdown
import com.example.data.model.SyncConfig
import com.example.data.model.TransferStatus
import com.example.data.model.TransferTask
import com.example.data.model.TransferType
import com.example.data.model.UserProfile
import com.example.data.remote.SupabaseApiClient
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class KadamCloudRepository(
    private val context: Context,
    private val api: SupabaseApiClient = SupabaseApiClient(),
    private val sessionStore: SessionStore = SessionStore(context),
    val offlineFileManager: OfflineFileManager = OfflineFileManager(context)
) {
    private val transferScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()

    private val _transfers = MutableStateFlow<List<TransferTask>>(emptyList())
    val transfers: StateFlow<List<TransferTask>> = _transfers.asStateFlow()

    // Cache signed URLs briefly in memory for thumbnails & previews
    private val signedUrlCache = mutableMapOf<String, Pair<String, Long>>()

    val sessionFlow: Flow<AuthSession?> = sessionStore.sessionFlow
    val cameraUploadsEnabledFlow: Flow<Boolean> = sessionStore.cameraUploadsEnabledFlow
    val hideCameraBannerFlow: Flow<Boolean> = sessionStore.hideCameraBannerFlow
    val hideSyncBannerFlow: Flow<Boolean> = sessionStore.hideSyncBannerFlow
    val gridModeFlow: Flow<Boolean> = sessionStore.gridModeFlow

    suspend fun setCameraUploadsEnabled(enabled: Boolean) = sessionStore.setCameraUploadsEnabled(enabled)
    suspend fun setHideCameraBanner(hide: Boolean) = sessionStore.setHideCameraBanner(hide)
    suspend fun setHideSyncBanner(hide: Boolean) = sessionStore.setHideSyncBanner(hide)
    suspend fun setGridMode(grid: Boolean) = sessionStore.setGridMode(grid)

    suspend fun signIn(email: String, password: String): Result<AuthSession> {
        val result = api.signIn(email, password)
        result.onSuccess { sessionStore.saveSession(it) }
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

    suspend fun trashFolder(folderId: String): Result<CloudFolder> = withValidSession {
        api.updateFolder(
            it.accessToken,
            folderId,
            mapOf("is_trashed" to true, "trashed_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun restoreFolder(folderId: String): Result<CloudFolder> = withValidSession {
        api.updateFolder(
            it.accessToken,
            folderId,
            mapOf("is_trashed" to false, "trashed_at" to null)
        )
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

    suspend fun toggleFileFavourite(file: CloudFile): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            file.id,
            mapOf("is_favourite" to !file.isFavourite, "updated_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun markFileOpened(fileId: String): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            fileId,
            mapOf("last_opened_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun trashFile(fileId: String): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            fileId,
            mapOf("is_trashed" to true, "trashed_at" to FormatUtils.currentIsoUtc())
        )
    }

    suspend fun restoreFile(fileId: String): Result<CloudFile> = withValidSession {
        api.updateFile(
            it.accessToken,
            fileId,
            mapOf("is_trashed" to false, "trashed_at" to null)
        )
    }

    suspend fun deleteFileForever(file: CloudFile): Result<Unit> = withValidSession { session ->
        api.deleteStorageObject(session.accessToken, file.storagePath)
        offlineFileManager.removeOfflineFile(file.id, file.name)
        api.deleteFileMetadataForever(session.accessToken, file.id)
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

    // ========================================================================
    // Uploads & Downloads with Live Progress, Cancellation & Retry
    // ========================================================================

    fun enqueueUpload(
        uri: Uri,
        targetFolderId: String?,
        overrideFileName: String? = null,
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
        launchUploadJob(task, uri, meta, onSuccess)
        return taskId
    }

    private fun launchUploadJob(
        task: TransferTask,
        uri: Uri,
        meta: UriMeta,
        onSuccess: (CloudFile) -> Unit
    ) {
        val job = transferScope.launch {
            updateTransfer(task.id) { it.copy(status = TransferStatus.IN_PROGRESS, errorMessage = null, transferredBytes = 0L) }
            try {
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
            } catch (_: CancellationException) {
                updateTransfer(task.id) { it.copy(status = TransferStatus.CANCELLED) }
            } catch (e: Exception) {
                updateTransfer(task.id) {
                    it.copy(status = TransferStatus.FAILED, errorMessage = e.message ?: "Upload failed")
                }
            } finally {
                activeJobs.remove(task.id)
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
                launchUploadJob(task, uri, meta, onUploadSuccess)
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
