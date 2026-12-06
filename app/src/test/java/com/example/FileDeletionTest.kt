package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.OfflineFileManager
import com.example.data.local.SessionStore
import com.example.data.model.AuthSession
import com.example.data.model.CloudFile
import com.example.data.remote.SupabaseApiClient
import com.example.data.remote.SupabaseConfig
import com.example.data.repository.KadamCloudRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FileDeletionTest {

    private val userId = "b6a3d7f5-4dc7-4134-afcd-45d3de9857e5"
    private val supabaseUrl = "https://ptwlvtjvmudisxauolzl.supabase.co"
    private val accessToken = "jwt-user-token"

    private val session = AuthSession(
        accessToken = accessToken,
        refreshToken = "refresh-token",
        userId = userId,
        email = "user@kadam.cloud",
        fullName = "Ajay Kadam",
        expiresAtEpochSec = Long.MAX_VALUE / 2
    )

    private class FakeDeletionBackend(
        private val userId: String,
        private val supabaseUrl: String
    ) {
        private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        private val fileAdapter = moshi.adapter(CloudFile::class.java)

        val storageObjects = linkedSetOf<String>()
        val dbFiles = linkedMapOf<String, CloudFile>()
        val dbAlbumItems = mutableListOf<Pair<String, String>>() // albumId to fileId
        val dbSharedLinks = mutableListOf<Pair<String, String>>() // linkId to fileId
        val requestLog = mutableListOf<Pair<String, String>>()

        var batchDeleteMode: BatchDeleteMode = BatchDeleteMode.SUPPORTED
        var singleDeleteErrorCode: Int? = null
        var failExtraTrashColumnsWith400 = false

        enum class BatchDeleteMode {
            SUPPORTED,
            EMPTY_ARRAY,
            METHOD_NOT_ALLOWED
        }

        fun client(): OkHttpClient {
            return OkHttpClient.Builder()
                .addInterceptor(Interceptor { chain ->
                    val req = chain.request()
                    val method = req.method
                    val path = req.url.encodedPath
                    val query = req.url.encodedQuery.orEmpty()
                    val fullPath = if (query.isEmpty()) path else "$path?$query"
                    requestLog += (method to fullPath)

                    val bodyString = req.body?.let { body ->
                        val buffer = Buffer()
                        body.writeTo(buffer)
                        buffer.readUtf8()
                    }.orEmpty()

                    val response = when {
                        // Batch storage DELETE /storage/v1/object/{bucket}
                        method == "DELETE" && path == "/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}" -> {
                            handleBatchStorageDelete(bodyString)
                        }
                        // Single storage DELETE /storage/v1/object/{bucket}/{objectPath}
                        method == "DELETE" && path.startsWith("/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/") -> {
                            val objectPath = path.removePrefix("/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/")
                            handleSingleStorageDelete(objectPath)
                        }
                        // PostgREST DELETE album_items
                        method == "DELETE" && path == "/rest/v1/album_items" -> {
                            val fileId = extractEqParam(query, "file_id")
                            dbAlbumItems.removeAll { it.second == fileId }
                            jsonResponse(204, "")
                        }
                        // PostgREST DELETE shared_links
                        method == "DELETE" && path == "/rest/v1/shared_links" -> {
                            val fileId = extractEqParam(query, "file_id")
                            dbSharedLinks.removeAll { it.second == fileId }
                            jsonResponse(204, "")
                        }
                        // PostgREST DELETE files
                        method == "DELETE" && path == "/rest/v1/files" -> {
                            val fileId = extractEqParam(query, "id")
                            dbFiles.remove(fileId)
                            jsonResponse(204, "")
                        }
                        // PostgREST PATCH files
                        method == "PATCH" && path == "/rest/v1/files" -> {
                            handleFilePatch(query, bodyString)
                        }
                        else -> jsonResponse(404, """{"message":"Unhandled mock route: $method $fullPath"}""")
                    }

                    response
                        .newBuilder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .build()
                })
                .build()
        }

        private fun handleBatchStorageDelete(bodyString: String): Response {
            return when (batchDeleteMode) {
                BatchDeleteMode.METHOD_NOT_ALLOWED -> {
                    jsonResponse(405, """{"message":"Method not allowed"}""")
                }
                BatchDeleteMode.EMPTY_ARRAY -> {
                    jsonResponse(200, "[]")
                }
                BatchDeleteMode.SUPPORTED -> {
                    val json = JSONObject(bodyString)
                    val prefixes = json.optJSONArray("prefixes") ?: JSONArray()
                    val deleted = JSONArray()
                    for (i in 0 until prefixes.length()) {
                        val key = prefixes.getString(i)
                        if (storageObjects.remove(key)) {
                            deleted.put(JSONObject().put("name", key))
                        }
                    }
                    jsonResponse(200, deleted.toString())
                }
            }
        }

        private fun handleSingleStorageDelete(objectPath: String): Response {
            singleDeleteErrorCode?.let { errCode ->
                return jsonResponse(errCode, """{"message":"RLS policy denied delete ($errCode)"}""")
            }
            return if (storageObjects.remove(objectPath)) {
                jsonResponse(200, """{"message":"Successfully deleted"}""")
            } else {
                jsonResponse(400, """{"statusCode":"404","error":"not_found","message":"Object not found"}""")
            }
        }

        private fun handleFilePatch(query: String, bodyString: String): Response {
            val fileId = extractEqParam(query, "id")
            val existing = dbFiles[fileId] ?: return jsonResponse(200, "[]")
            val patchJson = JSONObject(bodyString)
            if (failExtraTrashColumnsWith400 && (patchJson.has("trashed_at") || patchJson.has("updated_at"))) {
                return jsonResponse(400, """{"message":"column trashed_at does not exist"}""")
            }
            val updated = existing.copy(
                isTrashed = if (patchJson.has("is_trashed")) patchJson.getBoolean("is_trashed") else existing.isTrashed,
                trashedAt = if (patchJson.has("trashed_at") && !patchJson.isNull("trashed_at")) {
                    patchJson.optString("trashed_at")
                } else if (patchJson.has("trashed_at")) {
                    null
                } else {
                    existing.trashedAt
                }
            )
            dbFiles[fileId] = updated
            return jsonResponse(200, "[${fileAdapter.toJson(updated)}]")
        }

        private fun extractEqParam(query: String, key: String): String {
            return query.split("&")
                .firstOrNull { it.startsWith("$key=eq.") }
                ?.removePrefix("$key=eq.")
                .orEmpty()
        }

        private fun jsonResponse(code: Int, body: String): Response {
            return Response.Builder()
                .code(code)
                .message(if (code in 200..299) "OK" else "Error")
                .protocol(Protocol.HTTP_1_1)
                .request(okhttp3.Request.Builder().url(supabaseUrl).build())
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
    }

    private fun createApi(backend: FakeDeletionBackend): SupabaseApiClient {
        return SupabaseApiClient(
            client = backend.client(),
            baseUrlProvider = { supabaseUrl },
            anonKeyProvider = { "anon-test-key" }
        )
    }

    @Test
    fun deleteStorageObject_deletesViaBatchAndNormalizesPrefix() {
        runBlocking {
            val backend = FakeDeletionBackend(userId, supabaseUrl)
            val objectKey = "$userId/photo_101.jpg"
            backend.storageObjects.add(objectKey)
            val api = createApi(backend)

            val result = api.deleteStorageObject(accessToken, "/${SupabaseConfig.STORAGE_BUCKET}/$objectKey")

            assertTrue(result.isSuccess)
            assertFalse("Expected storage object to be deleted in Supabase", objectKey in backend.storageObjects)
            assertEquals(1, backend.requestLog.count { it.first == "DELETE" })
        }
    }

    @Test
    fun deleteStorageObject_fallsBackToSingleEndpointAndPropagatesRlsFailure() {
        runBlocking {
            val backend = FakeDeletionBackend(userId, supabaseUrl).apply {
                batchDeleteMode = FakeDeletionBackend.BatchDeleteMode.EMPTY_ARRAY
                singleDeleteErrorCode = 403
            }
            val objectKey = "$userId/photo_rls_blocked.jpg"
            backend.storageObjects.add(objectKey)
            val api = createApi(backend)

            val result = api.deleteStorageObject(accessToken, objectKey)

            assertTrue(result.isFailure)
            assertTrue("Blocked object must still remain in storage", objectKey in backend.storageObjects)
        }
    }

    @Test
    fun deleteFileForever_abortsMetadataDeleteWhenStorageDeleteFails() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val backend = FakeDeletionBackend(userId, supabaseUrl).apply {
                batchDeleteMode = FakeDeletionBackend.BatchDeleteMode.EMPTY_ARRAY
                singleDeleteErrorCode = 403
            }
            val objectKey = "$userId/img_keep.png"
            val cloudFile = CloudFile(
                id = "file-1",
                userId = userId,
                name = "img_keep.png",
                storagePath = objectKey,
                mimeType = "image/png",
                category = "image",
                isTrashed = true
            )
            backend.storageObjects.add(objectKey)
            backend.dbFiles[cloudFile.id] = cloudFile

            val sessionStore = SessionStore(context)
            sessionStore.saveSession(session)
            val offlineManager = OfflineFileManager(context)
            val offlineFile = offlineManager.getOfflineFile(cloudFile.id, cloudFile.name)
            offlineFile.writeText("cached-bytes")

            val repo = KadamCloudRepository(
                context = context,
                api = createApi(backend),
                sessionStore = sessionStore,
                offlineFileManager = offlineManager,
                supabaseUrlProvider = { supabaseUrl }
            )

            val result = repo.deleteFileForever(cloudFile)

            assertTrue("Expected repository to surface Storage delete failure", result.isFailure)
            assertTrue("DB row must remain so user can retry", cloudFile.id in backend.dbFiles)
            assertTrue("Storage object still exists", objectKey in backend.storageObjects)
            assertTrue("Offline file should remain until deletion succeeds", offlineFile.exists())
            offlineFile.delete()
        }
    }

    @Test
    fun deleteFileForever_deletesStorageDatabaseDependentsAndLocalCaches() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val backend = FakeDeletionBackend(userId, supabaseUrl)
            val objectKey = "$userId/img_gone.png"
            val cloudFile = CloudFile(
                id = "file-2",
                userId = userId,
                name = "img_gone.png",
                storagePath = objectKey,
                mimeType = "image/png",
                category = "image",
                isTrashed = true
            )
            backend.storageObjects.add(objectKey)
            backend.dbFiles[cloudFile.id] = cloudFile
            backend.dbAlbumItems.add("album-1" to cloudFile.id)
            backend.dbSharedLinks.add("link-1" to cloudFile.id)

            val sessionStore = SessionStore(context)
            sessionStore.saveSession(session)
            val offlineManager = OfflineFileManager(context)
            val offlineFile = offlineManager.getOfflineFile(cloudFile.id, cloudFile.name)
            val previewFile = offlineManager.getTempPreviewFile(cloudFile.id, cloudFile.name)
            offlineFile.writeText("offline")
            previewFile.writeText("preview")

            val repo = KadamCloudRepository(
                context = context,
                api = createApi(backend),
                sessionStore = sessionStore,
                offlineFileManager = offlineManager,
                supabaseUrlProvider = { supabaseUrl }
            )

            val result = repo.deleteFileForever(cloudFile)

            assertTrue(result.isSuccess)
            assertFalse("Storage object must be deleted from Supabase", objectKey in backend.storageObjects)
            assertFalse("File metadata must be deleted from Supabase DB", cloudFile.id in backend.dbFiles)
            assertTrue("Album links for deleted file must be cleaned up", backend.dbAlbumItems.isEmpty())
            assertTrue("Share links for deleted file must be cleaned up", backend.dbSharedLinks.isEmpty())
            assertFalse("Local offline copy must be deleted", offlineFile.exists())
            assertFalse("Local preview cache must be deleted", previewFile.exists())
        }
    }

    @Test
    fun trashFile_fallsBackWhenOptionalTimestampColumnsRejected() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val backend = FakeDeletionBackend(userId, supabaseUrl).apply {
                failExtraTrashColumnsWith400 = true
            }
            val cloudFile = CloudFile(
                id = "file-3",
                userId = userId,
                name = "img_trash.png",
                storagePath = "$userId/img_trash.png",
                mimeType = "image/png",
                category = "image",
                isTrashed = false
            )
            backend.dbFiles[cloudFile.id] = cloudFile

            val sessionStore = SessionStore(context)
            sessionStore.saveSession(session)
            val repo = KadamCloudRepository(
                context = context,
                api = createApi(backend),
                sessionStore = sessionStore,
                offlineFileManager = OfflineFileManager(context),
                supabaseUrlProvider = { supabaseUrl }
            )

            val result = repo.trashFile(cloudFile.id)

            assertTrue("Fallback PATCH should succeed", result.isSuccess)
            assertTrue(result.getOrThrow().isTrashed)
            assertTrue(backend.dbFiles[cloudFile.id]?.isTrashed == true)
        }
    }
}
