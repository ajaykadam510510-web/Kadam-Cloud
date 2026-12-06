package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AchievementRewards
import com.example.data.model.AuthSession
import com.example.data.model.CameraUploadSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSettings
import com.example.data.model.ChatThread
import com.example.data.model.HomeCustomizationSettings
import com.example.data.model.HomeSectionType
import com.example.data.model.SyncBackupSettings
import com.example.data.model.ViewedLinkRecord
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kadam_cloud_prefs")

class SessionStore(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
        val EXPIRES_AT = longPreferencesKey("expires_at_epoch_sec")
        val CAMERA_UPLOADS_ENABLED = booleanPreferencesKey("camera_uploads_enabled")
        val HIDE_CAMERA_BANNER = booleanPreferencesKey("hide_camera_banner")
        val HIDE_SYNC_BANNER = booleanPreferencesKey("hide_sync_banner")
        val VIEW_GRID_MODE = booleanPreferencesKey("view_grid_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIDE_RECENT_ACTIVITY = booleanPreferencesKey("hide_recent_activity")
        val GALLERY_SUBFOLDERS = booleanPreferencesKey("gallery_subfolders")
        val AUDIO_BACKGROUND = booleanPreferencesKey("audio_background")
        val PASSCODE_PIN = stringPreferencesKey("passcode_pin")
        val CAM_HOW_TO_UPLOAD = stringPreferencesKey("cam_how_to_upload")
        val CAM_CHARGING_ONLY = booleanPreferencesKey("cam_charging_only")
        val CAM_FILE_TYPE = stringPreferencesKey("cam_file_type")
        val CAM_INCLUDE_LOCATION = booleanPreferencesKey("cam_include_location")
        val CAM_VIDEO_QUALITY = stringPreferencesKey("cam_video_quality")
        val CAM_KEEP_DEVICE_NAMES = booleanPreferencesKey("cam_keep_device_names")
        val CAM_LOCAL_FOLDER_URI = stringPreferencesKey("cam_local_folder_uri")
        val CAM_LOCAL_FOLDER_PATH = stringPreferencesKey("cam_local_folder_path")
        val CAM_REMOTE_FOLDER_ID = stringPreferencesKey("cam_remote_folder_id")
        val CAM_REMOTE_FOLDER_NAME = stringPreferencesKey("cam_remote_folder_name")
        val CAM_SECONDARY_URI = stringPreferencesKey("cam_secondary_uri")
        val CAM_SECONDARY_LABEL = stringPreferencesKey("cam_secondary_label")
        val CAMERA_UPLOADED_URIS = stringSetPreferencesKey("camera_uploaded_uris")
        val SYNC_CONNECTION_TYPE = stringPreferencesKey("sync_connection_type")
        val SYNC_BATTERY_USAGE = stringPreferencesKey("sync_battery_usage")
        val SYNC_PAUSE_BATTERY_SAVER = booleanPreferencesKey("sync_pause_battery_saver")
        val CHAT_NOTIFICATIONS = booleanPreferencesKey("chat_notifications")
        val CHAT_STATUS = stringPreferencesKey("chat_status")
        val CHAT_AUTO_AWAY = booleanPreferencesKey("chat_auto_away")
        val CHAT_AUTO_AWAY_DELAY = stringPreferencesKey("chat_auto_away_delay")
        val CHAT_STATUS_PERSISTENCE = booleanPreferencesKey("chat_status_persistence")
        val CHAT_SHOW_LAST_SEEN = booleanPreferencesKey("chat_show_last_seen")
        val CHAT_IMAGE_QUALITY = stringPreferencesKey("chat_image_quality")
        val CHAT_VIDEO_QUALITY = stringPreferencesKey("chat_video_quality")
        val CHAT_LINK_PREVIEWS = booleanPreferencesKey("chat_link_previews")
        val LAST_SESSION_LABEL = stringPreferencesKey("last_session_label")
        val RECOVERY_KEY = stringPreferencesKey("recovery_key")
        val ACH_INVITES_SENT = intPreferencesKey("ach_invites_sent")
        val ACH_VPN_TRIAL = booleanPreferencesKey("ach_vpn_trial")
        val ACH_PASS_TRIAL = booleanPreferencesKey("ach_pass_trial")
        val CHAT_THREADS_JSON = stringPreferencesKey("chat_threads_json")
        val FILE_LABELS_JSON = stringPreferencesKey("file_labels_json")
        val HOME_SHOW_SHORTCUTS = booleanPreferencesKey("home_show_shortcuts")
        val HOME_SHOW_MY_ACCOUNT = booleanPreferencesKey("home_show_my_account")
        val HOME_SHOW_CONTINUE = booleanPreferencesKey("home_show_continue")
        val HOME_SHOW_DO_MORE = booleanPreferencesKey("home_show_do_more")
        val HOME_SHOW_VIEWED_LINKS = booleanPreferencesKey("home_show_viewed_links")
        val HOME_SECTION_ORDER_JSON = stringPreferencesKey("home_section_order_json")
        val VIEWED_LINKS_JSON = stringPreferencesKey("viewed_links_json")
    }

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val chatThreadsAdapter = moshi.adapter<List<ChatThread>>(
        Types.newParameterizedType(List::class.java, ChatThread::class.java)
    )
    private val fileLabelsAdapter = moshi.adapter<Map<String, String>>(
        Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
    )
    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val viewedLinksAdapter = moshi.adapter<List<ViewedLinkRecord>>(
        Types.newParameterizedType(List::class.java, ViewedLinkRecord::class.java)
    )

    val sessionFlow: Flow<AuthSession?> = context.dataStore.data.map { prefs ->
        val access = prefs[Keys.ACCESS_TOKEN] ?: return@map null
        val refresh = prefs[Keys.REFRESH_TOKEN] ?: return@map null
        val userId = prefs[Keys.USER_ID] ?: return@map null
        val email = prefs[Keys.USER_EMAIL] ?: ""
        val name = prefs[Keys.USER_NAME] ?: email.substringBefore("@")
        val expiresAt = prefs[Keys.EXPIRES_AT] ?: 0L
        if (access.isBlank() || userId.isBlank()) null
        else AuthSession(access, refresh, userId, email, name, expiresAt)
    }

    val cameraUploadsEnabledFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.CAMERA_UPLOADS_ENABLED] ?: false }

    val hideCameraBannerFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.HIDE_CAMERA_BANNER] ?: false }

    val hideSyncBannerFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.HIDE_SYNC_BANNER] ?: false }

    val gridModeFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.VIEW_GRID_MODE] ?: false }

    val themeModeFlow: Flow<String> =
        context.dataStore.data.map { it[Keys.THEME_MODE] ?: "Dark" }

    val hideRecentActivityFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.HIDE_RECENT_ACTIVITY] ?: false }

    val gallerySubfoldersFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.GALLERY_SUBFOLDERS] ?: true }

    val audioBackgroundFlow: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.AUDIO_BACKGROUND] ?: true }

    val passcodePinFlow: Flow<String?> =
        context.dataStore.data.map { it[Keys.PASSCODE_PIN]?.takeIf { p -> p.isNotBlank() } }

    val cameraUploadSettingsFlow: Flow<CameraUploadSettings> =
        context.dataStore.data.map { prefs ->
            CameraUploadSettings(
                enabled = prefs[Keys.CAMERA_UPLOADS_ENABLED] ?: false,
                howToUpload = prefs[Keys.CAM_HOW_TO_UPLOAD] ?: "Wi-Fi only",
                uploadOnlyWhileCharging = prefs[Keys.CAM_CHARGING_ONLY] ?: false,
                fileUploadType = prefs[Keys.CAM_FILE_TYPE] ?: "Photos and videos",
                includeLocationTags = prefs[Keys.CAM_INCLUDE_LOCATION] ?: false,
                videoQuality = prefs[Keys.CAM_VIDEO_QUALITY] ?: "Original",
                keepDeviceFileNames = prefs[Keys.CAM_KEEP_DEVICE_NAMES] ?: true,
                localCameraFolderUri = prefs[Keys.CAM_LOCAL_FOLDER_URI],
                localCameraFolderPath = prefs[Keys.CAM_LOCAL_FOLDER_PATH]
                    ?: if (prefs[Keys.CAM_LOCAL_FOLDER_URI].isNullOrBlank()) {
                        "Not linked — tap to select DCIM / Camera"
                    } else {
                        "/storage/emulated/0/DCIM/"
                    },
                remoteCameraFolderId = prefs[Keys.CAM_REMOTE_FOLDER_ID],
                remoteCameraFolderName = prefs[Keys.CAM_REMOTE_FOLDER_NAME] ?: "Camera uploads",
                secondaryMediaFolderUri = prefs[Keys.CAM_SECONDARY_URI],
                secondaryMediaFolderLabel = prefs[Keys.CAM_SECONDARY_LABEL]
            )
        }

    val cameraUploadedUrisFlow: Flow<Set<String>> =
        context.dataStore.data.map { it[Keys.CAMERA_UPLOADED_URIS] ?: emptySet() }

    val syncBackupSettingsFlow: Flow<SyncBackupSettings> =
        context.dataStore.data.map { prefs ->
            SyncBackupSettings(
                connectionType = prefs[Keys.SYNC_CONNECTION_TYPE] ?: "Wi-Fi or mobile data",
                batteryUsage = prefs[Keys.SYNC_BATTERY_USAGE] ?: "Sync always",
                pauseOnBatterySaver = prefs[Keys.SYNC_PAUSE_BATTERY_SAVER] ?: false
            )
        }

    val chatSettingsFlow: Flow<ChatSettings> =
        context.dataStore.data.map { prefs ->
            ChatSettings(
                notificationsEnabled = prefs[Keys.CHAT_NOTIFICATIONS] ?: true,
                status = prefs[Keys.CHAT_STATUS] ?: "Online",
                autoAway = prefs[Keys.CHAT_AUTO_AWAY] ?: true,
                autoAwayDelay = prefs[Keys.CHAT_AUTO_AWAY_DELAY] ?: "5 minutes",
                statusPersistence = prefs[Keys.CHAT_STATUS_PERSISTENCE] ?: false,
                showLastSeen = prefs[Keys.CHAT_SHOW_LAST_SEEN] ?: true,
                imageQuality = prefs[Keys.CHAT_IMAGE_QUALITY] ?: "Automatic",
                videoQuality = prefs[Keys.CHAT_VIDEO_QUALITY] ?: "Medium",
                linkPreviewsEnabled = prefs[Keys.CHAT_LINK_PREVIEWS] ?: true
            )
        }

    val lastSessionLabelFlow: Flow<String> =
        context.dataStore.data.map { it[Keys.LAST_SESSION_LABEL] ?: "Today" }

    val recoveryKeyFlow: Flow<String> =
        context.dataStore.data.map { it[Keys.RECOVERY_KEY] ?: "" }

    val achievementRewardsFlow: Flow<AchievementRewards> =
        context.dataStore.data.map { prefs ->
            AchievementRewards(
                invitationsSent = prefs[Keys.ACH_INVITES_SENT] ?: 0,
                vpnTrialStarted = prefs[Keys.ACH_VPN_TRIAL] ?: false,
                passTrialStarted = prefs[Keys.ACH_PASS_TRIAL] ?: false
            )
        }

    val chatThreadsFlow: Flow<List<ChatThread>> =
        context.dataStore.data.map { prefs ->
            val raw = prefs[Keys.CHAT_THREADS_JSON]
            val decoded = if (!raw.isNullOrBlank()) {
                runCatching { chatThreadsAdapter.fromJson(raw) }.getOrNull().orEmpty()
            } else {
                emptyList()
            }
            if (decoded.any { it.isNoteToSelf }) {
                decoded
            } else {
                val nowLabel = java.text.SimpleDateFormat("d/M/yyyy, h:mm a", java.util.Locale.getDefault())
                    .format(java.util.Date())
                listOf(
                    ChatThread(
                        id = "note_to_self",
                        title = "Note to self",
                        subtitle = "No conversation history",
                        updatedAtLabel = nowLabel,
                        isNoteToSelf = true
                    )
                ) + decoded
            }
        }

    val fileLabelsFlow: Flow<Map<String, String>> =
        context.dataStore.data.map { prefs ->
            val raw = prefs[Keys.FILE_LABELS_JSON]
            if (raw.isNullOrBlank()) emptyMap()
            else runCatching { fileLabelsAdapter.fromJson(raw) }.getOrNull().orEmpty()
        }

    val homeCustomizationFlow: Flow<HomeCustomizationSettings> =
        context.dataStore.data.map { prefs ->
            val rawOrder = prefs[Keys.HOME_SECTION_ORDER_JSON]
            val decodedOrder = if (!rawOrder.isNullOrBlank()) {
                runCatching { stringListAdapter.fromJson(rawOrder) }
                    .getOrNull()
                    ?.mapNotNull { name -> HomeSectionType.entries.firstOrNull { it.name == name } }
                    .orEmpty()
            } else {
                emptyList()
            }
            val missing = HomeSectionType.entries.filterNot { it in decodedOrder }
            val fullOrder = (decodedOrder + missing).distinct()
            HomeCustomizationSettings(
                showShortcuts = prefs[Keys.HOME_SHOW_SHORTCUTS] ?: true,
                showMyAccount = prefs[Keys.HOME_SHOW_MY_ACCOUNT] ?: true,
                showRecents = !(prefs[Keys.HIDE_RECENT_ACTIVITY] ?: false),
                showContinue = prefs[Keys.HOME_SHOW_CONTINUE] ?: true,
                showDoMore = prefs[Keys.HOME_SHOW_DO_MORE] ?: true,
                showViewedLinks = prefs[Keys.HOME_SHOW_VIEWED_LINKS] ?: true,
                sectionOrder = fullOrder
            )
        }

    val viewedLinksFlow: Flow<List<ViewedLinkRecord>> =
        context.dataStore.data.map { prefs ->
            val raw = prefs[Keys.VIEWED_LINKS_JSON]
            if (raw.isNullOrBlank()) emptyList()
            else runCatching { viewedLinksAdapter.fromJson(raw) }.getOrNull().orEmpty()
        }

    suspend fun getSession(): AuthSession? = sessionFlow.first()

    suspend fun saveSession(session: AuthSession) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.USER_EMAIL] = session.email
            prefs[Keys.USER_NAME] = session.fullName
            prefs[Keys.EXPIRES_AT] = session.expiresAtEpochSec
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
            prefs.remove(Keys.EXPIRES_AT)
            prefs.remove(Keys.PASSCODE_PIN)
        }
    }

    suspend fun setCameraUploadsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAMERA_UPLOADS_ENABLED] = enabled }
    }

    suspend fun setHideCameraBanner(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_CAMERA_BANNER] = hide }
    }

    suspend fun setHideSyncBanner(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_SYNC_BANNER] = hide }
    }

    suspend fun setGridMode(grid: Boolean) {
        context.dataStore.edit { it[Keys.VIEW_GRID_MODE] = grid }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setHideRecentActivity(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_RECENT_ACTIVITY] = hide }
    }

    suspend fun setGallerySubfolders(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GALLERY_SUBFOLDERS] = enabled }
    }

    suspend fun setAudioBackground(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUDIO_BACKGROUND] = enabled }
    }

    suspend fun setPasscodePin(pin: String?) {
        context.dataStore.edit { prefs ->
            if (pin.isNullOrBlank()) prefs.remove(Keys.PASSCODE_PIN)
            else prefs[Keys.PASSCODE_PIN] = pin
        }
    }

    suspend fun setCameraHowToUpload(mode: String) {
        context.dataStore.edit { it[Keys.CAM_HOW_TO_UPLOAD] = mode }
    }

    suspend fun setCameraChargingOnly(chargingOnly: Boolean) {
        context.dataStore.edit { it[Keys.CAM_CHARGING_ONLY] = chargingOnly }
    }

    suspend fun setCameraFileType(fileType: String) {
        context.dataStore.edit { it[Keys.CAM_FILE_TYPE] = fileType }
    }

    suspend fun setCameraIncludeLocation(include: Boolean) {
        context.dataStore.edit { it[Keys.CAM_INCLUDE_LOCATION] = include }
    }

    suspend fun setCameraVideoQuality(quality: String) {
        context.dataStore.edit { it[Keys.CAM_VIDEO_QUALITY] = quality }
    }

    suspend fun setCameraKeepDeviceNames(keep: Boolean) {
        context.dataStore.edit { it[Keys.CAM_KEEP_DEVICE_NAMES] = keep }
    }

    suspend fun setCameraLocalFolder(uri: String?, pathLabel: String) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.CAM_LOCAL_FOLDER_URI)
            else prefs[Keys.CAM_LOCAL_FOLDER_URI] = uri
            prefs[Keys.CAM_LOCAL_FOLDER_PATH] = pathLabel
        }
    }

    suspend fun markCameraUriUploaded(uriStr: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CAMERA_UPLOADED_URIS] ?: emptySet()
            if (uriStr !in current) {
                prefs[Keys.CAMERA_UPLOADED_URIS] = current + uriStr
            }
        }
    }

    suspend fun setCameraRemoteFolder(folderId: String?, folderName: String) {
        context.dataStore.edit { prefs ->
            if (folderId.isNullOrBlank()) prefs.remove(Keys.CAM_REMOTE_FOLDER_ID)
            else prefs[Keys.CAM_REMOTE_FOLDER_ID] = folderId
            prefs[Keys.CAM_REMOTE_FOLDER_NAME] = folderName
        }
    }

    suspend fun setCameraSecondaryFolder(uri: String?, label: String?) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.CAM_SECONDARY_URI)
                prefs.remove(Keys.CAM_SECONDARY_LABEL)
            } else {
                prefs[Keys.CAM_SECONDARY_URI] = uri
                if (!label.isNullOrBlank()) prefs[Keys.CAM_SECONDARY_LABEL] = label
            }
        }
    }

    suspend fun setSyncConnectionType(type: String) {
        context.dataStore.edit { it[Keys.SYNC_CONNECTION_TYPE] = type }
    }

    suspend fun setSyncBatteryUsage(mode: String) {
        context.dataStore.edit { it[Keys.SYNC_BATTERY_USAGE] = mode }
    }

    suspend fun setSyncPauseOnBatterySaver(pause: Boolean) {
        context.dataStore.edit { it[Keys.SYNC_PAUSE_BATTERY_SAVER] = pause }
    }

    suspend fun setChatNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHAT_NOTIFICATIONS] = enabled }
    }

    suspend fun setChatStatus(status: String) {
        context.dataStore.edit { it[Keys.CHAT_STATUS] = status }
    }

    suspend fun setChatAutoAway(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHAT_AUTO_AWAY] = enabled }
    }

    suspend fun setChatAutoAwayDelay(delay: String) {
        context.dataStore.edit { it[Keys.CHAT_AUTO_AWAY_DELAY] = delay }
    }

    suspend fun setChatStatusPersistence(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHAT_STATUS_PERSISTENCE] = enabled }
    }

    suspend fun setChatShowLastSeen(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHAT_SHOW_LAST_SEEN] = enabled }
    }

    suspend fun setChatImageQuality(quality: String) {
        context.dataStore.edit { it[Keys.CHAT_IMAGE_QUALITY] = quality }
    }

    suspend fun setChatVideoQuality(quality: String) {
        context.dataStore.edit { it[Keys.CHAT_VIDEO_QUALITY] = quality }
    }

    suspend fun setChatLinkPreviews(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHAT_LINK_PREVIEWS] = enabled }
    }

    suspend fun recordSessionTimestamp(label: String) {
        context.dataStore.edit { it[Keys.LAST_SESSION_LABEL] = label }
    }

    suspend fun getOrCreateRecoveryKey(userId: String): String {
        val existing = context.dataStore.data.first()[Keys.RECOVERY_KEY]
        if (!existing.isNullOrBlank()) return existing
        val seed = java.security.MessageDigest.getInstance("SHA-256")
            .digest("kadam:$userId:${java.util.UUID.randomUUID()}".toByteArray())
            .joinToString("") { "%02x".format(it) }
            .uppercase()
            .take(32)
            .chunked(4)
            .joinToString("-")
        context.dataStore.edit { it[Keys.RECOVERY_KEY] = seed }
        return seed
    }

    suspend fun incrementAchievementInvite() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACH_INVITES_SENT] = (prefs[Keys.ACH_INVITES_SENT] ?: 0) + 1
        }
    }

    suspend fun startVpnTrialReward() {
        context.dataStore.edit { it[Keys.ACH_VPN_TRIAL] = true }
    }

    suspend fun startPassTrialReward() {
        context.dataStore.edit { it[Keys.ACH_PASS_TRIAL] = true }
    }

    suspend fun sendChatMessage(threadId: String, title: String, contactEmail: String?, text: String) {
        val current = chatThreadsFlow.first().toMutableList()
        val nowLabel = java.text.SimpleDateFormat("d/M/yyyy, h:mm a", java.util.Locale.getDefault())
            .format(java.util.Date())
        val msg = ChatMessage(
            id = java.util.UUID.randomUUID().toString(),
            threadId = threadId,
            senderName = "You",
            text = text,
            timestampLabel = nowLabel,
            isFromMe = true
        )
        val idx = current.indexOfFirst { it.id == threadId }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(
                subtitle = text,
                updatedAtLabel = nowLabel,
                messages = existing.messages + msg
            )
        } else {
            current.add(
                ChatThread(
                    id = threadId,
                    title = title,
                    subtitle = text,
                    updatedAtLabel = nowLabel,
                    isNoteToSelf = threadId == "note_to_self",
                    contactEmail = contactEmail,
                    messages = listOf(msg)
                )
            )
        }
        context.dataStore.edit { it[Keys.CHAT_THREADS_JSON] = chatThreadsAdapter.toJson(current) }
    }

    suspend fun ensureChatThread(threadId: String, title: String, contactEmail: String?) {
        val current = chatThreadsFlow.first().toMutableList()
        if (current.none { it.id == threadId }) {
            val nowLabel = java.text.SimpleDateFormat("d/M/yyyy, h:mm a", java.util.Locale.getDefault())
                .format(java.util.Date())
            current.add(
                ChatThread(
                    id = threadId,
                    title = title,
                    subtitle = "No conversation history",
                    updatedAtLabel = nowLabel,
                    isNoteToSelf = false,
                    contactEmail = contactEmail,
                    messages = emptyList()
                )
            )
            context.dataStore.edit { it[Keys.CHAT_THREADS_JSON] = chatThreadsAdapter.toJson(current) }
        }
    }

    suspend fun clearChatThread(threadId: String) {
        val current = chatThreadsFlow.first().map { t ->
            if (t.id == threadId) t.copy(subtitle = "No conversation history", messages = emptyList())
            else t
        }
        context.dataStore.edit { it[Keys.CHAT_THREADS_JSON] = chatThreadsAdapter.toJson(current) }
    }

    suspend fun setFileLabels(fileIds: Collection<String>, label: String?) {
        if (fileIds.isEmpty()) return
        val current = fileLabelsFlow.first().toMutableMap()
        val normalized = label?.trim().orEmpty()
        fileIds.forEach { id ->
            if (normalized.isBlank()) current.remove(id) else current[id] = normalized
        }
        context.dataStore.edit { it[Keys.FILE_LABELS_JSON] = fileLabelsAdapter.toJson(current) }
    }

    suspend fun setHomeShortcutsVisible(visible: Boolean) {
        context.dataStore.edit { it[Keys.HOME_SHOW_SHORTCUTS] = visible }
    }

    suspend fun setHomeMyAccountVisible(visible: Boolean) {
        context.dataStore.edit { it[Keys.HOME_SHOW_MY_ACCOUNT] = visible }
    }

    suspend fun setHomeContinueVisible(visible: Boolean) {
        context.dataStore.edit { it[Keys.HOME_SHOW_CONTINUE] = visible }
    }

    suspend fun setHomeDoMoreVisible(visible: Boolean) {
        context.dataStore.edit { it[Keys.HOME_SHOW_DO_MORE] = visible }
    }

    suspend fun setHomeViewedLinksVisible(visible: Boolean) {
        context.dataStore.edit { it[Keys.HOME_SHOW_VIEWED_LINKS] = visible }
    }

    suspend fun setHomeSectionOrder(order: List<HomeSectionType>) {
        context.dataStore.edit {
            it[Keys.HOME_SECTION_ORDER_JSON] = stringListAdapter.toJson(order.map { s -> s.name })
        }
    }

    suspend fun resetHomeCustomization() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_SHOW_SHORTCUTS] = true
            prefs[Keys.HOME_SHOW_MY_ACCOUNT] = true
            prefs[Keys.HIDE_RECENT_ACTIVITY] = false
            prefs[Keys.HOME_SHOW_CONTINUE] = true
            prefs[Keys.HOME_SHOW_DO_MORE] = true
            prefs[Keys.HOME_SHOW_VIEWED_LINKS] = true
            prefs[Keys.HOME_SECTION_ORDER_JSON] = stringListAdapter.toJson(HomeSectionType.entries.map { it.name })
        }
    }

    suspend fun recordViewedLink(title: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        val cleanTitle = title.trim().ifBlank { cleanUrl }
        val nowLabel = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            .format(java.util.Date())
        val existing = viewedLinksFlow.first().filterNot { it.url == cleanUrl }
        val updated = (listOf(
            ViewedLinkRecord(
                id = java.util.UUID.randomUUID().toString(),
                title = cleanTitle,
                url = cleanUrl,
                viewedAtLabel = nowLabel
            )
        ) + existing).take(15)
        context.dataStore.edit { it[Keys.VIEWED_LINKS_JSON] = viewedLinksAdapter.toJson(updated) }
    }
}
