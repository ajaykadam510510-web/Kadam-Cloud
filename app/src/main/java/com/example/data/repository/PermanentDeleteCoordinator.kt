package com.example.data.repository

import com.example.data.model.AuthSession
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.remote.StoragePathUtils
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PermanentDeleteOutcome(
    val fileId: String,
    val deletedStorageObject: Boolean,
    val storageWasAlreadyMissing: Boolean,
    val dbRecordDeleted: Boolean
)

data class BatchDeleteFailure<T>(
    val item: T,
    val reason: String
)

data class BatchPermanentDeleteResult(
    val deletedFileIds: Set<String> = emptySet(),
    val deletedFolderIds: Set<String> = emptySet(),
    val failedFiles: List<BatchDeleteFailure<CloudFile>> = emptyList(),
    val failedFolders: List<BatchDeleteFailure<CloudFolder>> = emptyList()
) {
    val hasFailures: Boolean
        get() = failedFiles.isNotEmpty() || failedFolders.isNotEmpty()
}

/**
 * Coordinates safe permanent deletion of files and folders from Supabase Storage (`kadam-cloud-files`)
 * and PostgreSQL (`public.files` / `public.folders`):
 * 1. Validates user ownership before any network request.
 * 2. Reads the authoritative `storage_path` from `public.files` (never constructs paths from filenames).
 * 3. Deletes the object from Supabase Storage BEFORE deleting `public.files`.
 * 4. If the Storage object is already missing (404 / NoSuchKey), proceeds to clean up the stale DB row.
 * 5. If Storage deletion fails for any other reason, aborts DB deletion so metadata & UI remain intact for retry.
 * 6. For folder deletion / empty bin, deletes all descendant files from Storage + DB BEFORE deleting folders
 *    so `ON DELETE CASCADE` never leaves orphaned Storage objects.
 */
internal class PermanentDeleteCoordinator(
    private val fetchFileById: suspend (accessToken: String, userId: String, fileId: String) -> Result<CloudFile?>,
    private val fetchAllFolders: suspend (accessToken: String, userId: String) -> Result<List<CloudFolder>>,
    private val fetchAllFiles: suspend (accessToken: String, userId: String) -> Result<List<CloudFile>>,
    private val deleteOwnedStorageObject: suspend (
        accessToken: String,
        userId: String,
        storagePathOrUrl: String
    ) -> Result<Boolean>,
    private val deleteFileMetadataForever: suspend (
        accessToken: String,
        userId: String,
        fileId: String,
        requireDeletedRow: Boolean
    ) -> Result<Unit>,
    private val deleteFolderRow: suspend (accessToken: String, userId: String, folderId: String) -> Result<Unit>,
    private val onLocalFileCleanup: (CloudFile) -> Unit = {},
    private val supabaseUrlProvider: () -> String = { SupabaseConfig.url },
    private val bucket: String = SupabaseConfig.STORAGE_BUCKET
) {
    private val inFlightMutex = Mutex()
    private val inFlightFileIds = mutableSetOf<String>()

    suspend fun deleteFileForever(
        sessionProvider: suspend (suspend (AuthSession) -> Result<PermanentDeleteOutcome>) -> Result<PermanentDeleteOutcome>,
        file: CloudFile
    ): Result<PermanentDeleteOutcome> {
        val acquired = inFlightMutex.withLock {
            if (file.id in inFlightFileIds) {
                false
            } else {
                inFlightFileIds.add(file.id)
                true
            }
        }
        if (!acquired) {
            return Result.failure(SupabaseException(409, "Deletion already in progress for \"${file.name}\""))
        }
        return try {
            sessionProvider { session ->
                deleteSingleFileWithSession(session, file)
            }
        } finally {
            inFlightMutex.withLock {
                inFlightFileIds.remove(file.id)
            }
        }
    }

    suspend fun deleteFilesForever(
        sessionProvider: suspend (suspend (AuthSession) -> Result<BatchPermanentDeleteResult>) -> Result<BatchPermanentDeleteResult>,
        files: List<CloudFile>
    ): Result<BatchPermanentDeleteResult> {
        val distinct = files.distinctBy { it.id }
        if (distinct.isEmpty()) {
            return Result.success(BatchPermanentDeleteResult())
        }
        return sessionProvider { session ->
            val deletedIds = linkedSetOf<String>()
            val failures = mutableListOf<BatchDeleteFailure<CloudFile>>()

            for (file in distinct) {
                val acquired = inFlightMutex.withLock {
                    if (file.id in inFlightFileIds) false else {
                        inFlightFileIds.add(file.id)
                        true
                    }
                }
                if (!acquired) {
                    failures.add(BatchDeleteFailure(file, "Deletion already in progress"))
                    continue
                }
                try {
                    val outcomeRes = deleteSingleFileWithSession(session, file)
                    outcomeRes.fold(
                        onSuccess = { deletedIds.add(file.id) },
                        onFailure = { err ->
                            failures.add(
                                BatchDeleteFailure(
                                    file,
                                    err.message?.takeIf { it.isNotBlank() } ?: "Storage deletion failed"
                                )
                            )
                        }
                    )
                } finally {
                    inFlightMutex.withLock {
                        inFlightFileIds.remove(file.id)
                    }
                }
            }

            Result.success(
                BatchPermanentDeleteResult(
                    deletedFileIds = deletedIds,
                    failedFiles = failures
                )
            )
        }
    }

    suspend fun deleteFolderForever(
        sessionProvider: suspend (suspend (AuthSession) -> Result<BatchPermanentDeleteResult>) -> Result<BatchPermanentDeleteResult>,
        folder: CloudFolder
    ): Result<BatchPermanentDeleteResult> = sessionProvider { session ->
        if (folder.userId != session.userId) {
            return@sessionProvider Result.failure(
                SupabaseException(403, "Cannot permanently delete another user's folder")
            )
        }

        val allFolders = fetchAllFolders(session.accessToken, session.userId).getOrElse { err ->
            return@sessionProvider Result.failure(err)
        }
        val allFiles = fetchAllFiles(session.accessToken, session.userId).getOrElse { err ->
            return@sessionProvider Result.failure(err)
        }

        val subtreeIds = collectSubtreeFolderIds(rootIds = setOf(folder.id), allFolders = allFolders)
        val childFiles = allFiles.filter { it.folderId != null && it.folderId in subtreeIds }

        val deletedFileIds = linkedSetOf<String>()
        val failedFiles = mutableListOf<BatchDeleteFailure<CloudFile>>()

        for (file in childFiles) {
            val res = deleteSingleFileLocked(session, file)
            res.fold(
                onSuccess = { deletedFileIds.add(file.id) },
                onFailure = { err ->
                    failedFiles.add(
                        BatchDeleteFailure(
                            file,
                            err.message?.takeIf { it.isNotBlank() } ?: "Storage deletion failed"
                        )
                    )
                }
            )
        }

        if (failedFiles.isNotEmpty()) {
            val firstReason = failedFiles.first().reason
            return@sessionProvider Result.success(
                BatchPermanentDeleteResult(
                    deletedFileIds = deletedFileIds,
                    deletedFolderIds = emptySet(),
                    failedFiles = failedFiles,
                    failedFolders = listOf(
                        BatchDeleteFailure(
                            folder,
                            "Kept folder \"${folder.name}\" because ${failedFiles.size} file(s) failed storage deletion ($firstReason)"
                        )
                    )
                )
            )
        }

        val folderDeleteRes = deleteFolderRow(session.accessToken, session.userId, folder.id)
        if (folderDeleteRes.isFailure) {
            val reason = folderDeleteRes.exceptionOrNull()?.message ?: "Folder deletion failed"
            return@sessionProvider Result.success(
                BatchPermanentDeleteResult(
                    deletedFileIds = deletedFileIds,
                    deletedFolderIds = emptySet(),
                    failedFiles = emptyList(),
                    failedFolders = listOf(BatchDeleteFailure(folder, reason))
                )
            )
        }

        Result.success(
            BatchPermanentDeleteResult(
                deletedFileIds = deletedFileIds,
                deletedFolderIds = subtreeIds
            )
        )
    }

    suspend fun emptyRubbishBin(
        sessionProvider: suspend (suspend (AuthSession) -> Result<BatchPermanentDeleteResult>) -> Result<BatchPermanentDeleteResult>,
        fallbackTrashedFiles: List<CloudFile>,
        fallbackTrashedFolders: List<CloudFolder>
    ): Result<BatchPermanentDeleteResult> = sessionProvider { session ->
        val allFolders = fetchAllFolders(session.accessToken, session.userId).getOrElse { err ->
            return@sessionProvider Result.failure(err)
        }
        val allFiles = fetchAllFiles(session.accessToken, session.userId).getOrElse { err ->
            return@sessionProvider Result.failure(err)
        }

        val trashedFolders = (allFolders.filter { it.isTrashed } + fallbackTrashedFolders)
            .filter { it.userId == session.userId }
            .distinctBy { it.id }
        val trashedFolderIds = trashedFolders.map { it.id }.toSet()
        val trashedSubtreeIds = collectSubtreeFolderIds(trashedFolderIds, allFolders)

        val filesToDelete = (allFiles.filter { it.isTrashed || (it.folderId != null && it.folderId in trashedSubtreeIds) } + fallbackTrashedFiles)
            .filter { it.userId == session.userId }
            .distinctBy { it.id }

        val deletedFileIds = linkedSetOf<String>()
        val failedFiles = mutableListOf<BatchDeleteFailure<CloudFile>>()

        for (file in filesToDelete) {
            val res = deleteSingleFileLocked(session, file)
            res.fold(
                onSuccess = { deletedFileIds.add(file.id) },
                onFailure = { err ->
                    failedFiles.add(
                        BatchDeleteFailure(
                            file,
                            err.message?.takeIf { it.isNotBlank() } ?: "Storage deletion failed"
                        )
                    )
                }
            )
        }

        val failedFileFolderIds = failedFiles.mapNotNull { it.item.folderId }.toSet()
        val deletedFolderIds = linkedSetOf<String>()
        val failedFolders = mutableListOf<BatchDeleteFailure<CloudFolder>>()

        // Delete deepest folders first, or root trashed folders without failed descendants
        val rootTrashedFolders = trashedFolders.filter { it.parentId == null || it.parentId !in trashedFolderIds }
        val orderedTrashedFolders = (rootTrashedFolders + trashedFolders).distinctBy { it.id }

        for (folder in orderedTrashedFolders) {
            if (folder.id in deletedFolderIds) continue
            val folderSubtree = collectSubtreeFolderIds(setOf(folder.id), allFolders)
            val blockedByFailedFile = folderSubtree.any { it in failedFileFolderIds }
            if (blockedByFailedFile) {
                failedFolders.add(
                    BatchDeleteFailure(
                        folder,
                        "Skipped folder \"${folder.name}\" because one or more files inside could not be deleted from storage"
                    )
                )
                continue
            }
            val delRes = deleteFolderRow(session.accessToken, session.userId, folder.id)
            delRes.fold(
                onSuccess = { deletedFolderIds.addAll(folderSubtree) },
                onFailure = { err ->
                    failedFolders.add(
                        BatchDeleteFailure(
                            folder,
                            err.message?.takeIf { it.isNotBlank() } ?: "Folder deletion failed"
                        )
                    )
                }
            )
        }

        Result.success(
            BatchPermanentDeleteResult(
                deletedFileIds = deletedFileIds,
                deletedFolderIds = deletedFolderIds,
                failedFiles = failedFiles,
                failedFolders = failedFolders
            )
        )
    }

    private suspend fun deleteSingleFileLocked(
        session: AuthSession,
        file: CloudFile
    ): Result<PermanentDeleteOutcome> {
        val acquired = inFlightMutex.withLock {
            if (file.id in inFlightFileIds) false else {
                inFlightFileIds.add(file.id)
                true
            }
        }
        if (!acquired) {
            return Result.failure(SupabaseException(409, "Deletion already in progress for \"${file.name}\""))
        }
        return try {
            deleteSingleFileWithSession(session, file)
        } finally {
            inFlightMutex.withLock {
                inFlightFileIds.remove(file.id)
            }
        }
    }

    private suspend fun deleteSingleFileWithSession(
        session: AuthSession,
        file: CloudFile
    ): Result<PermanentDeleteOutcome> {
        if (file.userId != session.userId) {
            return Result.failure(
                SupabaseException(403, "Refusing to delete a file belonging to another user")
            )
        }

        // Fetch authoritative DB record so we always use `public.files.storage_path`
        val fetchedRes = fetchFileById(session.accessToken, session.userId, file.id)
        if (fetchedRes.isFailure) {
            return Result.failure(fetchedRes.exceptionOrNull()!!)
        }
        val dbFile = fetchedRes.getOrNull()

        val baseUrl = supabaseUrlProvider().trim().trimEnd('/')
        if (dbFile == null) {
            // DB record is already gone; still ensure any owned Storage object is cleaned up safely
            val ownedFallbackPath = StoragePathUtils.extractOwnedStoragePath(
                rawValue = file.storagePath,
                authenticatedUserId = session.userId,
                supabaseUrl = baseUrl,
                bucket = bucket
            )
            if (ownedFallbackPath != null) {
                val storageRes = deleteOwnedStorageObject(session.accessToken, session.userId, ownedFallbackPath)
                if (storageRes.isFailure) {
                    return Result.failure(storageRes.exceptionOrNull()!!)
                }
                val deletedObj = storageRes.getOrThrow()
                onLocalFileCleanup(file)
                return Result.success(
                    PermanentDeleteOutcome(
                        fileId = file.id,
                        deletedStorageObject = deletedObj,
                        storageWasAlreadyMissing = !deletedObj,
                        dbRecordDeleted = false
                    )
                )
            }
            onLocalFileCleanup(file)
            return Result.success(
                PermanentDeleteOutcome(
                    fileId = file.id,
                    deletedStorageObject = false,
                    storageWasAlreadyMissing = true,
                    dbRecordDeleted = false
                )
            )
        }

        if (dbFile.userId != session.userId) {
            return Result.failure(
                SupabaseException(403, "Refusing to delete a file belonging to another user")
            )
        }

        val ownedStoragePath = StoragePathUtils.extractOwnedStoragePath(
            rawValue = dbFile.storagePath,
            authenticatedUserId = session.userId,
            supabaseUrl = baseUrl,
            bucket = bucket
        ) ?: return Result.failure(
            SupabaseException(
                403,
                "Invalid or unauthorized storage_path for \"${dbFile.name}\""
            )
        )

        // Step 1: Delete from Supabase Storage (`kadam-cloud-files`) BEFORE deleting `public.files`
        val storageRes = deleteOwnedStorageObject(session.accessToken, session.userId, ownedStoragePath)
        if (storageRes.isFailure) {
            return Result.failure(storageRes.exceptionOrNull()!!)
        }
        val deletedFromStorage = storageRes.getOrThrow()

        // Step 2: Delete `public.files` record only after Storage deletion succeeds (or object was already missing)
        val dbDeleteRes = deleteFileMetadataForever(
            session.accessToken,
            session.userId,
            dbFile.id,
            true
        )
        if (dbDeleteRes.isFailure) {
            return Result.failure(dbDeleteRes.exceptionOrNull()!!)
        }

        onLocalFileCleanup(dbFile)
        return Result.success(
            PermanentDeleteOutcome(
                fileId = dbFile.id,
                deletedStorageObject = deletedFromStorage,
                storageWasAlreadyMissing = !deletedFromStorage,
                dbRecordDeleted = true
            )
        )
    }

    private fun collectSubtreeFolderIds(
        rootIds: Set<String>,
        allFolders: List<CloudFolder>
    ): Set<String> {
        val result = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        rootIds.forEach { id ->
            if (result.add(id)) queue.addLast(id)
        }
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            allFolders.forEach { folder ->
                if (folder.parentId == current && result.add(folder.id)) {
                    queue.addLast(folder.id)
                }
            }
        }
        return result
    }
}
