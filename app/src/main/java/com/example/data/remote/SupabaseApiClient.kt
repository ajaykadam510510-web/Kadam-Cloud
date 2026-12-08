package com.example.data.remote

import com.example.data.model.AlbumItem
import com.example.data.model.AuthSession
import com.example.data.model.CloudFile
import com.example.data.model.CloudFolder
import com.example.data.model.ContactItem
import com.example.data.model.MediaAlbum
import com.example.data.model.SharedLink
import com.example.data.model.SyncConfig
import com.example.data.model.UserProfile
import com.squareup.moshi.Json
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class SupabaseAuthUser(
    val id: String,
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "expires_at") val expiresAt: Long? = null,
    val user: SupabaseAuthUser? = null
)

@JsonClass(generateAdapter = true)
data class SignedUrlResponse(
    val signedURL: String? = null,
    val signedUrl: String? = null
)

class SupabaseException(val code: Int, override val message: String) : Exception(message)

class SupabaseApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build(),
    private val baseUrlProvider: () -> String = { SupabaseConfig.url },
    private val anonKeyProvider: () -> String = { SupabaseConfig.anonKey }
) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val baseUrl: String
        get() = baseUrlProvider().trim().trimEnd('/')

    private val anonKey: String
        get() = anonKeyProvider().trim()

    private inline fun <reified T> listAdapter(): JsonAdapter<List<T>> {
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return moshi.adapter(type)
    }

    private fun requireConfigured() {
        val hasHttpScheme = baseUrl.startsWith("https://") || baseUrl.startsWith("http://")
        if (!hasHttpScheme ||
            baseUrl.contains("your-project-id", ignoreCase = true) ||
            anonKey.isEmpty() ||
            anonKey.contains("your-supabase-anon-key", ignoreCase = true)
        ) {
            throw SupabaseException(
                400,
                "Supabase is not configured. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
            )
        }
    }

    private val jsonMapAdapter: JsonAdapter<Map<String, Any?>> =
        moshi.adapter(Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java))

    private fun parseErrorMessage(body: String?, fallbackCode: Int): String {
        if (body.isNullOrBlank()) return "Request failed ($fallbackCode)"
        return try {
            val map = jsonMapAdapter.fromJson(body) ?: return body.take(200)
            listOf("error_description", "msg", "message", "error")
                .firstNotNullOfOrNull { key -> (map[key] as? String)?.takeIf { it.isNotBlank() } }
                ?: "Request failed ($fallbackCode)"
        } catch (_: Exception) {
            body.take(200)
        }
    }

    private fun isStorageNotFoundResponse(httpCode: Int, body: String?): Boolean {
        if (httpCode == 404) return true
        if (httpCode != 400 || body.isNullOrBlank()) return false
        return try {
            val map = jsonMapAdapter.fromJson(body) ?: return false
            val statusCode = map["statusCode"]?.toString()
            val error = map["error"] as? String
            val code = map["code"] as? String
            statusCode == "404" ||
                error.equals("not_found", ignoreCase = true) ||
                code.equals("NoSuchKey", ignoreCase = true)
        } catch (_: Exception) {
            false
        }
    }

    // ========================================================================
    // Authentication
    // ========================================================================

    suspend fun signUp(email: String, password: String, fullName: String): Result<AuthSession?> =
        withContext(Dispatchers.IO) {
            runCatching {
                requireConfigured()
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                    put("data", JSONObject().apply { put("full_name", fullName.trim()) })
                }.toString()

                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/signup")
                    .addHeader("apikey", anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                client.newCall(req).execute().use { res ->
                    val bodyStr = res.body?.string()
                    if (!res.isSuccessful) {
                        throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                    }
                    val parsed = bodyStr?.let { moshi.adapter(SupabaseAuthResponse::class.java).fromJson(it) }
                    if (parsed?.accessToken != null && parsed.user != null) {
                        toAuthSession(parsed, fullName.trim())
                    } else {
                        null // Email confirmation required
                    }
                }
            }
        }

    suspend fun signIn(email: String, password: String): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                requireConfigured()
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                }.toString()

                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/token?grant_type=password")
                    .addHeader("apikey", anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                client.newCall(req).execute().use { res ->
                    val bodyStr = res.body?.string()
                    if (!res.isSuccessful) {
                        throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                    }
                    val parsed = bodyStr?.let { moshi.adapter(SupabaseAuthResponse::class.java).fromJson(it) }
                        ?: throw SupabaseException(500, "Empty auth response")
                    toAuthSession(parsed, null)
                }
            }
        }

    suspend fun refreshSession(refreshToken: String): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                requireConfigured()
                val payload = JSONObject().apply {
                    put("refresh_token", refreshToken)
                }.toString()

                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
                    .addHeader("apikey", anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                client.newCall(req).execute().use { res ->
                    val bodyStr = res.body?.string()
                    if (!res.isSuccessful) {
                        throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                    }
                    val parsed = bodyStr?.let { moshi.adapter(SupabaseAuthResponse::class.java).fromJson(it) }
                        ?: throw SupabaseException(500, "Empty refresh response")
                    toAuthSession(parsed, null)
                }
            }
        }

    suspend fun signOut(accessToken: String) = withContext(Dispatchers.IO) {
        runCatching {
            if (baseUrl.isBlank() || anonKey.isBlank()) return@runCatching
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/logout")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().close()
        }
    }

    suspend fun updatePassword(accessToken: String, newPassword: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                requireConfigured()
                val payload = JSONObject().apply { put("password", newPassword) }.toString()
                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/user")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .addHeader("Content-Type", "application/json")
                    .put(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    val bodyStr = res.body?.string()
                    if (!res.isSuccessful) {
                        throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                    }
                }
            }
        }

    suspend fun updateEmail(accessToken: String, newEmail: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                requireConfigured()
                val trimmed = newEmail.trim()
                val payload = JSONObject().apply { put("email", trimmed) }.toString()
                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/user")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .addHeader("Content-Type", "application/json")
                    .put(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    val bodyStr = res.body?.string()
                    if (!res.isSuccessful) {
                        throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                    }
                    trimmed
                }
            }
        }

    suspend fun sendPasswordReset(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                requireConfigured()
                val payload = JSONObject().apply { put("email", email.trim()) }.toString()
                val req = Request.Builder()
                    .url("$baseUrl/auth/v1/recover")
                    .addHeader("apikey", anonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    val bodyStr = res.body?.string()
                    if (!res.isSuccessful) {
                        throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                    }
                }
            }
        }

    private fun toAuthSession(res: SupabaseAuthResponse, fallbackName: String?): AuthSession {
        val access = res.accessToken ?: throw SupabaseException(401, "Missing access token")
        val refresh = res.refreshToken ?: ""
        val user = res.user ?: throw SupabaseException(401, "Missing user payload")
        val email = user.email ?: ""
        val metaName = (user.userMetadata?.get("full_name") as? String)?.takeIf { it.isNotBlank() }
        val name = metaName ?: fallbackName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")
        val expiresAt = res.expiresAt ?: ((System.currentTimeMillis() / 1000L) + (res.expiresIn ?: 3600L))
        return AuthSession(
            accessToken = access,
            refreshToken = refresh,
            userId = user.id,
            email = email,
            fullName = name,
            expiresAtEpochSec = expiresAt
        )
    }

    // ========================================================================
    // PostgREST Generic Helpers
    // ========================================================================

    private fun baseRestRequest(accessToken: String, pathAndQuery: String): Request.Builder {
        requireConfigured()
        return Request.Builder()
            .url("$baseUrl/rest/v1/$pathAndQuery")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
    }

    private inline fun <reified T> executeListGet(accessToken: String, pathAndQuery: String): List<T> {
        val req = baseRestRequest(accessToken, pathAndQuery).get().build()
        client.newCall(req).execute().use { res ->
            val bodyStr = res.body?.string()
            if (!res.isSuccessful) {
                throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
            }
            if (bodyStr.isNullOrBlank()) return emptyList()
            return listAdapter<T>().fromJson(bodyStr) ?: emptyList()
        }
    }

    private inline fun <reified T> executePostReturningList(
        accessToken: String,
        table: String,
        jsonBody: String
    ): List<T> {
        val req = baseRestRequest(accessToken, table)
            .addHeader("Prefer", "return=representation")
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { res ->
            val bodyStr = res.body?.string()
            if (!res.isSuccessful) {
                throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
            }
            if (bodyStr.isNullOrBlank()) return emptyList()
            return listAdapter<T>().fromJson(bodyStr) ?: emptyList()
        }
    }

    private inline fun <reified T> executePatchReturningList(
        accessToken: String,
        pathAndQuery: String,
        jsonBody: String
    ): List<T> {
        val req = baseRestRequest(accessToken, pathAndQuery)
            .addHeader("Prefer", "return=representation")
            .patch(jsonBody.toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { res ->
            val bodyStr = res.body?.string()
            if (!res.isSuccessful) {
                throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
            }
            if (bodyStr.isNullOrBlank()) return emptyList()
            return listAdapter<T>().fromJson(bodyStr) ?: emptyList()
        }
    }

    private fun executeDelete(accessToken: String, pathAndQuery: String) {
        val req = baseRestRequest(accessToken, pathAndQuery).delete().build()
        client.newCall(req).execute().use { res ->
            val bodyStr = res.body?.string()
            if (!res.isSuccessful) {
                throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
            }
        }
    }

    // ========================================================================
    // Profiles
    // ========================================================================

    suspend fun fetchProfile(accessToken: String, userId: String): Result<UserProfile?> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet<UserProfile>(
                    accessToken,
                    "profiles?id=eq.${enc(userId)}&select=*"
                ).firstOrNull()
            }
        }

    suspend fun getOrCreateProfile(session: AuthSession): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = executeListGet<UserProfile>(
                    session.accessToken,
                    "profiles?id=eq.${enc(session.userId)}&select=*"
                )
                if (existing.isNotEmpty()) {
                    existing.first()
                } else {
                    val payload = JSONObject().apply {
                        put("id", session.userId)
                        put("email", session.email)
                        put("full_name", session.fullName)
                    }.toString()
                    executePostReturningList<UserProfile>(session.accessToken, "profiles", payload).first()
                }
            }
        }

    suspend fun updateProfileName(accessToken: String, userId: String, fullName: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply { put("full_name", fullName.trim()) }.toString()
                executePatchReturningList<UserProfile>(
                    accessToken,
                    "profiles?id=eq.${enc(userId)}",
                    payload
                ).first()
            }
        }

    suspend fun updateProfileAvatar(accessToken: String, userId: String, avatarPath: String): Result<UserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = jsonMapAdapter.toJson(mapOf("avatar_path" to avatarPath))
                val updated = executePatchReturningList<UserProfile>(
                    accessToken,
                    "profiles?id=eq.${enc(userId)}",
                    payload
                ).firstOrNull()
                    ?: throw SupabaseException(404, "Profile row not found or avatar update not permitted")
                if (updated.id != userId || updated.avatarPath != avatarPath) {
                    throw SupabaseException(500, "Profile avatar update verification failed")
                }
                updated
            }
        }

    // ========================================================================
    // Folders & Files
    // ========================================================================

    suspend fun fetchAllFolders(accessToken: String, userId: String): Result<List<CloudFolder>> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet(
                    accessToken,
                    "folders?user_id=eq.${enc(userId)}&select=*&order=name.asc"
                )
            }
        }

    suspend fun createFolder(
        accessToken: String,
        userId: String,
        name: String,
        parentId: String?
    ): Result<CloudFolder> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("user_id", userId)
                if (parentId != null) put("parent_id", parentId) else put("parent_id", JSONObject.NULL)
                put("name", name.trim())
            }.toString()
            executePostReturningList<CloudFolder>(accessToken, "folders", payload).first()
        }
    }

    suspend fun updateFolder(
        accessToken: String,
        folderId: String,
        fields: Map<String, Any?>
    ): Result<CloudFolder> = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject()
            fields.forEach { (k, v) -> json.put(k, v ?: JSONObject.NULL) }
            executePatchReturningList<CloudFolder>(
                accessToken,
                "folders?id=eq.${enc(folderId)}",
                json.toString()
            ).firstOrNull()
                ?: throw SupabaseException(403, "Folder not found or update denied by permissions")
        }
    }

    suspend fun deleteFolderForever(accessToken: String, folderId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                runCatching {
                    executeDelete(accessToken, "shared_links?folder_id=eq.${enc(folderId)}")
                }
                executeDelete(accessToken, "folders?id=eq.${enc(folderId)}")
            }
        }

    suspend fun fetchAllFiles(accessToken: String, userId: String): Result<List<CloudFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet(
                    accessToken,
                    "files?user_id=eq.${enc(userId)}&select=*&order=updated_at.desc"
                )
            }
        }

    suspend fun insertFileMetadata(
        accessToken: String,
        userId: String,
        folderId: String?,
        name: String,
        storagePath: String,
        mimeType: String,
        sizeBytes: Long,
        category: String,
        durationSeconds: Int?
    ): Result<CloudFile> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("user_id", userId)
                if (folderId != null) put("folder_id", folderId) else put("folder_id", JSONObject.NULL)
                put("name", name)
                put("storage_path", storagePath)
                put("mime_type", mimeType)
                put("size_bytes", sizeBytes)
                put("category", category)
                if (durationSeconds != null) put("duration_seconds", durationSeconds)
            }.toString()
            executePostReturningList<CloudFile>(accessToken, "files", payload).first()
        }
    }

    suspend fun updateFile(
        accessToken: String,
        fileId: String,
        fields: Map<String, Any?>
    ): Result<CloudFile> = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject()
            fields.forEach { (k, v) -> json.put(k, v ?: JSONObject.NULL) }
            executePatchReturningList<CloudFile>(
                accessToken,
                "files?id=eq.${enc(fileId)}",
                json.toString()
            ).firstOrNull()
                ?: throw SupabaseException(403, "File not found or update denied by permissions")
        }
    }

    suspend fun deleteFileMetadataForever(accessToken: String, fileId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                runCatching {
                    executeDelete(accessToken, "album_items?file_id=eq.${enc(fileId)}")
                }
                runCatching {
                    executeDelete(accessToken, "shared_links?file_id=eq.${enc(fileId)}")
                }
                executeDelete(accessToken, "files?id=eq.${enc(fileId)}")
            }
        }

    // ========================================================================
    // Shared Links, Albums, Contacts, Sync Configs
    // ========================================================================

    suspend fun fetchSharedLinks(accessToken: String, userId: String): Result<List<SharedLink>> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet(
                    accessToken,
                    "shared_links?user_id=eq.${enc(userId)}&select=*&order=created_at.desc"
                )
            }
        }

    suspend fun createSharedLink(
        accessToken: String,
        userId: String,
        fileId: String?,
        folderId: String?,
        itemName: String,
        shareToken: String,
        signedUrl: String,
        expiresAtIso: String
    ): Result<SharedLink> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("user_id", userId)
                if (fileId != null) put("file_id", fileId)
                if (folderId != null) put("folder_id", folderId)
                put("item_name", itemName)
                put("share_token", shareToken)
                put("signed_url", signedUrl)
                put("expires_at", expiresAtIso)
                put("allow_download", true)
            }.toString()
            executePostReturningList<SharedLink>(accessToken, "shared_links", payload).first()
        }
    }

    suspend fun deleteSharedLink(accessToken: String, linkId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeDelete(accessToken, "shared_links?id=eq.${enc(linkId)}")
            }
        }

    suspend fun fetchAlbums(accessToken: String, userId: String): Result<List<MediaAlbum>> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet(accessToken, "albums?user_id=eq.${enc(userId)}&select=*&order=created_at.desc")
            }
        }

    suspend fun createAlbum(accessToken: String, userId: String, name: String, kind: String): Result<MediaAlbum> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("user_id", userId)
                    put("name", name.trim())
                    put("kind", kind)
                }.toString()
                executePostReturningList<MediaAlbum>(accessToken, "albums", payload).first()
            }
        }

    suspend fun fetchAlbumItems(accessToken: String, userId: String): Result<List<AlbumItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet(accessToken, "album_items?user_id=eq.${enc(userId)}&select=*")
            }
        }

    suspend fun addFileToAlbum(accessToken: String, userId: String, albumId: String, fileId: String): Result<AlbumItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("user_id", userId)
                    put("album_id", albumId)
                    put("file_id", fileId)
                }.toString()
                executePostReturningList<AlbumItem>(accessToken, "album_items", payload).first()
            }
        }

    suspend fun fetchContacts(accessToken: String, userId: String): Result<List<ContactItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet(accessToken, "contacts?user_id=eq.${enc(userId)}&select=*&order=contact_name.asc")
            }
        }

    suspend fun addContact(accessToken: String, userId: String, name: String, email: String): Result<ContactItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("user_id", userId)
                    put("contact_name", name.trim())
                    put("contact_email", email.trim())
                }.toString()
                executePostReturningList<ContactItem>(accessToken, "contacts", payload).first()
            }
        }

    suspend fun deleteContact(accessToken: String, contactId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeDelete(accessToken, "contacts?id=eq.${enc(contactId)}")
            }
        }

    suspend fun fetchSyncConfigs(accessToken: String, userId: String): Result<List<SyncConfig>> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeListGet(accessToken, "sync_configs?user_id=eq.${enc(userId)}&select=*&order=created_at.desc")
            }
        }

    suspend fun createSyncConfig(
        accessToken: String,
        userId: String,
        localTreeUri: String,
        localFolderName: String,
        remoteFolderId: String?,
        remoteFolderName: String
    ): Result<SyncConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("user_id", userId)
                put("local_tree_uri", localTreeUri)
                put("local_folder_name", localFolderName)
                if (remoteFolderId != null) put("remote_folder_id", remoteFolderId)
                put("remote_folder_name", remoteFolderName)
                put("enabled", true)
            }.toString()
            executePostReturningList<SyncConfig>(accessToken, "sync_configs", payload).first()
        }
    }

    suspend fun updateSyncConfig(
        accessToken: String,
        syncId: String,
        fields: Map<String, Any?>
    ): Result<SyncConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject()
            fields.forEach { (k, v) -> json.put(k, v ?: JSONObject.NULL) }
            executePatchReturningList<SyncConfig>(
                accessToken,
                "sync_configs?id=eq.${enc(syncId)}",
                json.toString()
            ).first()
        }
    }

    suspend fun deleteSyncConfig(accessToken: String, syncId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                executeDelete(accessToken, "sync_configs?id=eq.${enc(syncId)}")
            }
        }

    // ========================================================================
    // Supabase Storage (Private Bucket + Streaming Upload/Download + Signed URLs)
    // ========================================================================

    suspend fun uploadObject(
        accessToken: String,
        storagePath: String,
        mimeType: String,
        totalBytes: Long,
        openStream: () -> InputStream?,
        onProgress: (Long) -> Unit,
        upsert: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val encodedPath = encodeStoragePath(storagePath)
            val url = "$baseUrl/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/$encodedPath"

            val requestBody = object : RequestBody() {
                override fun contentType(): MediaType? = mimeType.toMediaTypeOrNull()
                override fun contentLength(): Long = if (totalBytes > 0L) totalBytes else -1L
                override fun writeTo(sink: BufferedSink) {
                    val input = openStream() ?: throw IOException("Unable to open file stream")
                    input.use { stream ->
                        val buffer = ByteArray(16 * 1024)
                        var uploaded = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            sink.write(buffer, 0, read)
                            uploaded += read
                            onProgress(uploaded)
                        }
                    }
                }
            }

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("x-upsert", if (upsert) "true" else "false")
                .post(requestBody)
                .build()

            client.newCall(req).execute().use { res ->
                val bodyStr = res.body?.string()
                if (!res.isSuccessful) {
                    throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                }
            }
        }
    }

    suspend fun createSignedUrl(
        accessToken: String,
        storagePath: String,
        expiresInSeconds: Int = 3600
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val encodedPath = encodeStoragePath(storagePath)
            val url = "$baseUrl/storage/v1/object/sign/${SupabaseConfig.STORAGE_BUCKET}/$encodedPath"
            val payload = jsonMapAdapter.toJson(mapOf("expiresIn" to expiresInSeconds))

            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { res ->
                val bodyStr = res.body?.string()
                if (!res.isSuccessful) {
                    throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                }
                val parsed = bodyStr?.let { moshi.adapter(SignedUrlResponse::class.java).fromJson(it) }
                val rawSigned = parsed?.signedURL ?: parsed?.signedUrl
                    ?: throw SupabaseException(500, "Missing signed URL in response")
                when {
                    rawSigned.startsWith("http") -> rawSigned
                    rawSigned.startsWith("/storage/v1") -> "$baseUrl$rawSigned"
                    rawSigned.startsWith("/") -> "$baseUrl/storage/v1$rawSigned"
                    else -> "$baseUrl/storage/v1/$rawSigned"
                }
            }
        }
    }

    suspend fun downloadFileViaSignedUrl(
        signedUrl: String,
        destinationFile: File,
        expectedSize: Long,
        onProgress: (Long, Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(signedUrl).get().build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    throw SupabaseException(res.code, "Download failed (${res.code})")
                }
                val body = res.body ?: throw IOException("Empty download body")
                val total = if (body.contentLength() > 0L) body.contentLength() else expectedSize
                destinationFile.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, total)
                        }
                    }
                }
                destinationFile
            }
        }
    }

    suspend fun copyStorageObject(
        accessToken: String,
        sourcePath: String,
        destinationPath: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val url = "$baseUrl/storage/v1/object/copy"
            val payload = jsonMapAdapter.toJson(
                mapOf(
                    "bucketId" to SupabaseConfig.STORAGE_BUCKET,
                    "sourceKey" to sourcePath,
                    "destinationKey" to destinationPath
                )
            )
            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                val bodyStr = res.body?.string()
                if (!res.isSuccessful) {
                    throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                }
            }
        }
    }

    suspend fun deleteStorageObject(accessToken: String, storagePath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                requireConfigured()
                val cleanPath = StoragePathUtils.extractBucketObjectPath(
                    rawValue = storagePath,
                    supabaseUrl = baseUrl,
                    bucket = SupabaseConfig.STORAGE_BUCKET
                ) ?: storagePath.trim().trimStart('/').removePrefix("${SupabaseConfig.STORAGE_BUCKET}/")

                if (cleanPath.isBlank()) return@runCatching

                // Primary Supabase Storage removal endpoint: DELETE /storage/v1/object/{bucket} with {"prefixes":[...]}
                val batchUrl = "$baseUrl/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}"
                val batchBody = JSONObject().apply {
                    put("prefixes", JSONArray(listOf(cleanPath)))
                }.toString()
                val batchReq = Request.Builder()
                    .url(batchUrl)
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .addHeader("Content-Type", "application/json")
                    .delete(batchBody.toRequestBody(jsonMediaType))
                    .build()

                var confirmedDeleted = false
                client.newCall(batchReq).execute().use { res ->
                    val bodyStr = res.body?.string()
                    when {
                        res.isSuccessful -> {
                            val deletedCount = runCatching {
                                JSONArray(bodyStr ?: "[]").length()
                            }.getOrDefault(0)
                            if (deletedCount > 0) {
                                confirmedDeleted = true
                            }
                        }
                        res.code == 404 || res.code == 405 -> {
                            // Fallback to single-object DELETE endpoint below
                        }
                        else -> {
                            throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                        }
                    }
                }

                if (confirmedDeleted) return@runCatching

                // Single-object endpoint gives explicit 403/400 errors if RLS blocks delete, or 404/not_found if absent
                val encodedPath = encodeStoragePath(cleanPath)
                val singleUrl = "$baseUrl/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/$encodedPath"
                val singleReq = Request.Builder()
                    .url(singleUrl)
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .delete()
                    .build()
                client.newCall(singleReq).execute().use { res ->
                    val bodyStr = res.body?.string()
                    if (!res.isSuccessful && !isStorageNotFoundResponse(res.code, bodyStr)) {
                        throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                    }
                }
            }
        }

    /**
     * Deletes a storage object ONLY after verifying it belongs to [authenticatedUserId]'s folder
     * inside [SupabaseConfig.STORAGE_BUCKET]. Returns `true` if deleted, `false` if already missing.
     */
    suspend fun deleteOwnedStorageObject(
        accessToken: String,
        authenticatedUserId: String,
        storagePathOrUrl: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            requireConfigured()
            val ownedPath = StoragePathUtils.extractOwnedStoragePath(
                rawValue = storagePathOrUrl,
                authenticatedUserId = authenticatedUserId,
                supabaseUrl = baseUrl,
                bucket = SupabaseConfig.STORAGE_BUCKET
            ) ?: throw SupabaseException(
                403,
                "Refusing to delete object outside authenticated user's folder"
            )
            val encodedPath = encodeStoragePath(ownedPath)
            val url = "$baseUrl/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/$encodedPath"
            val req = Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { res ->
                val bodyStr = res.body?.string()
                when {
                    res.isSuccessful -> true
                    isStorageNotFoundResponse(res.code, bodyStr) -> false
                    else -> throw SupabaseException(res.code, parseErrorMessage(bodyStr, res.code))
                }
            }
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun encodeStoragePath(path: String): String =
        path.split("/").joinToString("/") { segment ->
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
}
