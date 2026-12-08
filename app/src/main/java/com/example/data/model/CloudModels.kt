package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val expiresAtEpochSec: Long
)

@JsonClass(generateAdapter = true)
data class UserProfile(
    val id: String,
    val email: String,
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "avatar_path") val avatarPath: String? = null,
    val plan: String = "Free",
    @Json(name = "storage_quota_bytes") val storageQuotaBytes: Long = 21_474_836_480L, // 20 GB
    @Json(name = "created_at") val createdAt: String = ""
)

data class AvatarUpdateResult(
    val profile: UserProfile,
    val signedUrl: String,
    val previousAvatarPath: String? = null,
    val previousAvatarDeleted: Boolean = false,
    val cleanupWarning: String? = null
)

@JsonClass(generateAdapter = true)
data class CloudFolder(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "parent_id") val parentId: String? = null,
    val name: String,
    @Json(name = "is_favourite") val isFavourite: Boolean = false,
    @Json(name = "is_trashed") val isTrashed: Boolean = false,
    @Json(name = "trashed_at") val trashedAt: String? = null,
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "updated_at") val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class CloudFile(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "folder_id") val folderId: String? = null,
    val name: String,
    @Json(name = "storage_path") val storagePath: String,
    @Json(name = "mime_type") val mimeType: String = "application/octet-stream",
    @Json(name = "size_bytes") val sizeBytes: Long = 0L,
    val category: String = "other",
    @Json(name = "duration_seconds") val durationSeconds: Int? = null,
    @Json(name = "is_favourite") val isFavourite: Boolean = false,
    @Json(name = "is_offline") val isOffline: Boolean = false,
    @Json(name = "is_trashed") val isTrashed: Boolean = false,
    @Json(name = "trashed_at") val trashedAt: String? = null,
    @Json(name = "last_opened_at") val lastOpenedAt: String? = null,
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "updated_at") val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class SharedLink(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "file_id") val fileId: String? = null,
    @Json(name = "folder_id") val folderId: String? = null,
    @Json(name = "item_name") val itemName: String,
    @Json(name = "share_token") val shareToken: String,
    @Json(name = "signed_url") val signedUrl: String,
    @Json(name = "expires_at") val expiresAt: String,
    @Json(name = "allow_download") val allowDownload: Boolean = true,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class MediaAlbum(
    val id: String,
    @Json(name = "user_id") val userId: String,
    val name: String,
    val kind: String = "album", // "album" or "playlist"
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class AlbumItem(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "album_id") val albumId: String,
    @Json(name = "file_id") val fileId: String,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class ContactItem(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "contact_name") val contactName: String,
    @Json(name = "contact_email") val contactEmail: String,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class SyncConfig(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "local_tree_uri") val localTreeUri: String,
    @Json(name = "local_folder_name") val localFolderName: String,
    @Json(name = "remote_folder_id") val remoteFolderId: String? = null,
    @Json(name = "remote_folder_name") val remoteFolderName: String,
    val enabled: Boolean = true,
    @Json(name = "last_synced_at") val lastSyncedAt: String? = null,
    @Json(name = "created_at") val createdAt: String = ""
)

enum class TransferType { UPLOAD, DOWNLOAD }
enum class TransferStatus { QUEUED, IN_PROGRESS, COMPLETED, FAILED, CANCELLED }

data class TransferTask(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val totalBytes: Long,
    val transferredBytes: Long,
    val type: TransferType,
    val status: TransferStatus,
    val errorMessage: String? = null,
    val sourceUri: String? = null,
    val targetFolderId: String? = null,
    val targetFile: CloudFile? = null,
    val saveOffline: Boolean = false
) {
    val progress: Float
        get() = if (totalBytes > 0L) (transferredBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class SortField { NAME, DATE, SIZE, TYPE }
enum class SortDirection { ASC, DESC }
enum class MediaTimelineGrouping { YEARS, MONTHS, ALL }
enum class MediaGridSize(val label: String, val columns: Int) {
    COMPACT("Compact", 4),
    DEFAULT("Default", 3),
    LARGE("Large", 2)
}

data class StorageBreakdown(
    val totalUsedBytes: Long = 0L,
    val quotaBytes: Long = 21_474_836_480L,
    val imagesBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val documentsBytes: Long = 0L,
    val otherBytes: Long = 0L,
    val trashBytes: Long = 0L
)

data class CameraUploadSettings(
    val enabled: Boolean = false,
    val howToUpload: String = "Wi-Fi only",
    val uploadOnlyWhileCharging: Boolean = false,
    val fileUploadType: String = "Photos and videos",
    val includeLocationTags: Boolean = false,
    val videoQuality: String = "Original",
    val keepDeviceFileNames: Boolean = true,
    val localCameraFolderUri: String? = null,
    val localCameraFolderPath: String = "/storage/emulated/0/DCIM/",
    val remoteCameraFolderId: String? = null,
    val remoteCameraFolderName: String = "Camera uploads",
    val secondaryMediaFolderUri: String? = null,
    val secondaryMediaFolderLabel: String? = null
)

data class SyncBackupSettings(
    val connectionType: String = "Wi-Fi or mobile data",
    val batteryUsage: String = "Sync always",
    val pauseOnBatterySaver: Boolean = false
)

data class ChatSettings(
    val notificationsEnabled: Boolean = true,
    val status: String = "Online",
    val autoAway: Boolean = true,
    val autoAwayDelay: String = "5 minutes",
    val statusPersistence: Boolean = false,
    val showLastSeen: Boolean = true,
    val imageQuality: String = "Automatic",
    val videoQuality: String = "Medium",
    val linkPreviewsEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ChatMessage(
    val id: String,
    val threadId: String,
    val senderName: String,
    val text: String,
    val timestampLabel: String,
    val isFromMe: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ChatThread(
    val id: String,
    val title: String,
    val subtitle: String,
    val updatedAtLabel: String,
    val isNoteToSelf: Boolean = false,
    val contactEmail: String? = null,
    val messages: List<ChatMessage> = emptyList()
)

data class AchievementRewards(
    val invitationsSent: Int = 0,
    val vpnTrialStarted: Boolean = false,
    val passTrialStarted: Boolean = false
) {
    val unlockedBytes: Long
        get() {
            val gb = 1024L * 1024L * 1024L
            var total = invitationsSent * 5L * gb
            if (vpnTrialStarted) total += 5L * gb
            if (passTrialStarted) total += 5L * gb
            return total
        }
}

enum class HomeSectionType(val title: String) {
    RECENTS("Recents"),
    CONTINUE("Continue where you left off"),
    DO_MORE("Do more with Kadam Cloud"),
    VIEWED_LINKS("Viewed links")
}

data class HomeCustomizationSettings(
    val showShortcuts: Boolean = true,
    val showMyAccount: Boolean = true,
    val showRecents: Boolean = true,
    val showContinue: Boolean = true,
    val showDoMore: Boolean = true,
    val showViewedLinks: Boolean = true,
    val sectionOrder: List<HomeSectionType> = HomeSectionType.entries.toList()
)

@JsonClass(generateAdapter = true)
data class ViewedLinkRecord(
    val id: String,
    val title: String,
    val url: String,
    val viewedAtLabel: String
)
