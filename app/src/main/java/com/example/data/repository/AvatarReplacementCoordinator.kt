package com.example.data.repository

import com.example.data.model.AuthSession
import com.example.data.model.AvatarUpdateResult
import com.example.data.model.UserProfile
import com.example.data.remote.StoragePathUtils
import com.example.data.remote.SupabaseConfig
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.InputStream
import java.util.Locale
import java.util.UUID

/**
 * Coordinates atomic-like profile avatar replacement on Supabase:
 * 1. Serializes concurrent avatar updates via [Mutex] to prevent race conditions.
 * 2. Reads existing `profiles.avatar_path` before uploading.
 * 3. Uploads new image under a unique filename in `<auth.uid>/avatars/<ts>-<uuid>.<ext>`.
 * 4. Updates `profiles.avatar_path` and verifies the DB response matches the new path.
 * 5. Rolls back newly uploaded object if DB update/verification fails (preserving the old avatar).
 * 6. Only after upload + DB update succeed, deletes the previous user-owned object inside `avatars/`.
 */
internal class AvatarReplacementCoordinator(
    private val fetchProfile: suspend (accessToken: String, userId: String) -> Result<UserProfile?>,
    private val getOrCreateProfile: suspend (AuthSession) -> Result<UserProfile>,
    private val uploadObject: suspend (
        accessToken: String,
        storagePath: String,
        mimeType: String,
        totalBytes: Long,
        openStream: () -> InputStream?
    ) -> Result<Unit>,
    private val updateProfileAvatar: suspend (
        accessToken: String,
        userId: String,
        avatarPath: String
    ) -> Result<UserProfile>,
    private val createSignedUrl: suspend (accessToken: String, storagePath: String) -> Result<String>,
    private val deleteOwnedStorageObject: suspend (
        accessToken: String,
        userId: String,
        storagePathOrUrl: String
    ) -> Result<Boolean>,
    private val supabaseUrlProvider: () -> String = { SupabaseConfig.url },
    private val bucket: String = SupabaseConfig.STORAGE_BUCKET,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val randomId: () -> String = { UUID.randomUUID().toString().replace("-", "").take(8) }
) {
    private val mutex = Mutex()

    suspend fun replaceAvatar(
        sessionProvider: suspend (suspend (AuthSession) -> Result<AvatarUpdateResult>) -> Result<AvatarUpdateResult>,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        openStream: () -> InputStream?
    ): Result<AvatarUpdateResult> = mutex.withLock {
        sessionProvider { session ->
            val fetchedRes = fetchProfile(session.accessToken, session.userId)
            val existingProfile = if (fetchedRes.isSuccess) {
                fetchedRes.getOrNull() ?: getOrCreateProfile(session).getOrElse { err ->
                    return@sessionProvider Result.failure(err)
                }
            } else {
                return@sessionProvider Result.failure(fetchedRes.exceptionOrNull()!!)
            }

            val baseSupabaseUrl = supabaseUrlProvider().trim().trimEnd('/')
            val previousOwnedAvatarPath = StoragePathUtils.extractOwnedAvatarFolderPath(
                rawValue = existingProfile.avatarPath,
                authenticatedUserId = session.userId,
                supabaseUrl = baseSupabaseUrl,
                bucket = bucket
            )

            val ext = sanitizeImageExtension(fileName, mimeType)
            var newStoragePath = "${session.userId}/avatars/${nowMillis()}-${randomId()}.$ext"
            if (newStoragePath == previousOwnedAvatarPath) {
                newStoragePath = "${session.userId}/avatars/${nowMillis()}-${randomId()}-2.$ext"
            }
            val resolvedMime = if (mimeType.startsWith("image/", ignoreCase = true)) mimeType else "image/jpeg"

            val uploadRes = uploadObject(
                session.accessToken,
                newStoragePath,
                resolvedMime,
                sizeBytes,
                openStream
            )
            if (uploadRes.isFailure) {
                return@sessionProvider Result.failure(uploadRes.exceptionOrNull()!!)
            }

            val patchRes = updateProfileAvatar(session.accessToken, session.userId, newStoragePath)
            if (patchRes.isFailure) {
                if (newStoragePath != previousOwnedAvatarPath) {
                    runCatching {
                        deleteOwnedStorageObject(session.accessToken, session.userId, newStoragePath)
                    }
                }
                return@sessionProvider Result.failure(patchRes.exceptionOrNull()!!)
            }
            val updatedProfile = patchRes.getOrThrow()

            val signedUrl = createSignedUrl(session.accessToken, newStoragePath).getOrNull() ?: ""

            var previousDeleted = false
            var cleanupWarning: String? = null
            if (previousOwnedAvatarPath != null && previousOwnedAvatarPath != newStoragePath) {
                val deleteRes = deleteOwnedStorageObject(
                    session.accessToken,
                    session.userId,
                    previousOwnedAvatarPath
                )
                deleteRes.fold(
                    onSuccess = {
                        previousDeleted = true
                    },
                    onFailure = { err ->
                        previousDeleted = false
                        val detail = err.message?.takeIf { it.isNotBlank() } ?: "storage deletion failed"
                        cleanupWarning = "Profile image updated, but the previous image could not be deleted ($detail)."
                    }
                )
            }

            Result.success(
                AvatarUpdateResult(
                    profile = updatedProfile,
                    signedUrl = signedUrl,
                    previousAvatarPath = previousOwnedAvatarPath,
                    previousAvatarDeleted = previousDeleted,
                    cleanupWarning = cleanupWarning
                )
            )
        }
    }

    companion object {
        internal fun sanitizeImageExtension(fileName: String, mimeType: String): String {
            val fromName = fileName.substringAfterLast('.', "").lowercase(Locale.US)
                .filter { it.isLetterOrDigit() }
            if (fromName in setOf("jpg", "jpeg", "png", "webp", "gif", "heic")) {
                return fromName
            }
            return when (mimeType.lowercase(Locale.US)) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                "image/heic" -> "heic"
                else -> "jpg"
            }
        }
    }
}
