package com.example

import com.example.data.model.AuthSession
import com.example.data.model.UserProfile
import com.example.data.remote.StoragePathUtils
import com.example.data.remote.SupabaseApiClient
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseException
import com.example.data.repository.AvatarReplacementCoordinator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class AvatarReplacementTest {

    private val userId = "b6a3d7f5-4dc7-4134-afcd-45d3de9857e5"
    private val otherUserId = "aaaaaaaa-1111-2222-3333-444444444444"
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

    // ------------------------------------------------------------------------
    // StoragePathUtils & Ownership / URL Parsing Tests
    // ------------------------------------------------------------------------

    @Test
    fun extractOwnedStoragePath_handlesRelativeAndPublicAndSignedUrls() {
        val expected = "$userId/avatar_1796552321393.jpg"

        assertEquals(
            expected,
            StoragePathUtils.extractOwnedStoragePath(expected, userId, supabaseUrl, SupabaseConfig.STORAGE_BUCKET)
        )
        assertEquals(
            expected,
            StoragePathUtils.extractOwnedStoragePath("/$expected", userId, supabaseUrl, SupabaseConfig.STORAGE_BUCKET)
        )
        assertEquals(
            expected,
            StoragePathUtils.extractOwnedStoragePath(
                "kadam-cloud-files/$expected",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertEquals(
            expected,
            StoragePathUtils.extractOwnedStoragePath(
                "$supabaseUrl/storage/v1/object/public/kadam-cloud-files/$expected",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertEquals(
            expected,
            StoragePathUtils.extractOwnedStoragePath(
                "$supabaseUrl/storage/v1/object/sign/kadam-cloud-files/$expected?token=abc123",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertEquals(
            expected,
            StoragePathUtils.extractOwnedStoragePath(
                "$supabaseUrl/storage/v1/object/authenticated/kadam-cloud-files/$expected",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
    }

    @Test
    fun extractOwnedStoragePath_rejectsForeignUserExternalUrlWrongBucketAndTraversal() {
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "$otherUserId/avatar_999.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "$supabaseUrl/storage/v1/object/public/kadam-cloud-files/$otherUserId/avatar_999.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "https://lh3.googleusercontent.com/a/avatar.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "$supabaseUrl/storage/v1/object/public/other-bucket/$userId/avatar_999.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "$userId/../$otherUserId/avatar_999.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "avatar_only_filename.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
    }

    // ------------------------------------------------------------------------
    // End-to-End Coordinator + SupabaseApiClient (Mock OkHttp Supabase Server)
    // ------------------------------------------------------------------------

    private class FakeSupabaseBackend(
        private val userId: String,
        initialAvatar: String?,
        private val supabaseUrl: String
    ) {
        private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        private val profileAdapter = moshi.adapter(UserProfile::class.java)

        val storageObjects = linkedMapOf<String, ByteArray>()
        var currentAvatarUrl: String? = initialAvatar
        val requestLog = mutableListOf<Pair<String, String>>()

        var failNextUpload = false
        var failNextPatch = false
        var mismatchPatchUrl = false
        var deleteFailureCode: Int? = null
        var simulateDelete400NoSuchKey = false
        var uploadDelayMs = 0L

        init {
            if (initialAvatar != null && initialAvatar.startsWith("$userId/")) {
                storageObjects[initialAvatar] = byteArrayOf(1, 2, 3)
            }
        }

        fun createClient(): OkHttpClient {
            val interceptor = Interceptor { chain ->
                val req = chain.request()
                val method = req.method
                val path = req.url.encodedPath
                val query = req.url.encodedQuery
                requestLog.add(method to path + (if (query != null) "?$query" else ""))

                val authHeader = req.header("Authorization")
                if (authHeader != "Bearer jwt-user-token") {
                    return@Interceptor jsonResponse(req, 401, """{"message":"Unauthorized"}""")
                }

                when {
                    // GET /rest/v1/profiles
                    method == "GET" && path == "/rest/v1/profiles" -> {
                        val profile = UserProfile(
                            id = userId,
                            email = "user@kadam.cloud",
                            fullName = "Ajay Kadam",
                            avatarUrl = currentAvatarUrl
                        )
                        jsonResponse(req, 200, "[${profileAdapter.toJson(profile)}]")
                    }

                    // PATCH /rest/v1/profiles
                    method == "PATCH" && path == "/rest/v1/profiles" -> {
                        if (failNextPatch) {
                            failNextPatch = false
                            return@Interceptor jsonResponse(req, 500, """{"message":"Database write failed"}""")
                        }
                        val buf = Buffer()
                        req.body?.writeTo(buf)
                        val bodyMap = moshi.adapter(Map::class.java).fromJson(buf.readUtf8())
                        val requestedAvatar = bodyMap?.get("avatar_url") as? String
                        if (mismatchPatchUrl) {
                            mismatchPatchUrl = false
                        } else {
                            currentAvatarUrl = requestedAvatar
                        }
                        val profile = UserProfile(
                            id = userId,
                            email = "user@kadam.cloud",
                            fullName = "Ajay Kadam",
                            avatarUrl = currentAvatarUrl
                        )
                        jsonResponse(req, 200, "[${profileAdapter.toJson(profile)}]")
                    }

                    // POST /storage/v1/object/sign/kadam-cloud-files/...
                    method == "POST" && path.startsWith("/storage/v1/object/sign/${SupabaseConfig.STORAGE_BUCKET}/") -> {
                        val objPath = path.removePrefix("/storage/v1/object/sign/${SupabaseConfig.STORAGE_BUCKET}/")
                        jsonResponse(
                            req,
                            200,
                            """{"signedURL":"/object/sign/${SupabaseConfig.STORAGE_BUCKET}/$objPath?token=signed"}"""
                        )
                    }

                    // POST /storage/v1/object/kadam-cloud-files/...
                    method == "POST" && path.startsWith("/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/") -> {
                        if (uploadDelayMs > 0L) Thread.sleep(uploadDelayMs)
                        if (failNextUpload) {
                            failNextUpload = false
                            return@Interceptor jsonResponse(req, 500, """{"message":"Upload failed"}""")
                        }
                        val objPath = path.removePrefix("/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/")
                        // Enforce RLS check: first segment == auth.uid()
                        if (objPath.substringBefore('/') != userId) {
                            return@Interceptor jsonResponse(req, 403, """{"message":"RLS denied"}""")
                        }
                        val buf = Buffer()
                        req.body?.writeTo(buf)
                        storageObjects[objPath] = buf.readByteArray()
                        jsonResponse(req, 200, """{"Key":"${SupabaseConfig.STORAGE_BUCKET}/$objPath"}""")
                    }

                    // DELETE /storage/v1/object/kadam-cloud-files/...
                    method == "DELETE" && path.startsWith("/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/") -> {
                        val objPath = path.removePrefix("/storage/v1/object/${SupabaseConfig.STORAGE_BUCKET}/")
                        if (objPath.substringBefore('/') != userId) {
                            return@Interceptor jsonResponse(req, 403, """{"message":"RLS delete denied"}""")
                        }
                        deleteFailureCode?.let { code ->
                            deleteFailureCode = null
                            return@Interceptor jsonResponse(req, code, """{"message":"Delete failed ($code)"}""")
                        }
                        if (simulateDelete400NoSuchKey) {
                            simulateDelete400NoSuchKey = false
                            return@Interceptor jsonResponse(
                                req,
                                400,
                                """{"statusCode":"404","error":"not_found","message":"Object not found","code":"NoSuchKey"}"""
                            )
                        }
                        if (!storageObjects.containsKey(objPath)) {
                            return@Interceptor jsonResponse(
                                req,
                                400,
                                """{"statusCode":"404","error":"not_found","message":"Object not found","code":"NoSuchKey"}"""
                            )
                        }
                        storageObjects.remove(objPath)
                        jsonResponse(req, 200, """{"message":"Successfully deleted"}""")
                    }

                    else -> jsonResponse(req, 404, """{"message":"Unhandled route: $method $path"}""")
                }
            }
            return OkHttpClient.Builder().addInterceptor(interceptor).build()
        }

        private fun jsonResponse(req: okhttp3.Request, code: Int, body: String): Response =
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("HTTP $code")
                .body(body.toResponseBody("application/json; charset=utf-8".toMediaType()))
                .build()
    }

    private fun buildCoordinator(backend: FakeSupabaseBackend): AvatarReplacementCoordinator {
        val api = SupabaseApiClient(
            client = backend.createClient(),
            baseUrlProvider = { supabaseUrl },
            anonKeyProvider = { "test-anon-key" }
        )
        val seq = AtomicInteger(1)
        return AvatarReplacementCoordinator(
            fetchProfile = { token, uid -> api.fetchProfile(token, uid) },
            getOrCreateProfile = { s -> api.getOrCreateProfile(s) },
            uploadObject = { token, path, mime, bytes, openStream ->
                api.uploadObject(token, path, mime, bytes, openStream, {}, upsert = false)
            },
            updateProfileAvatar = { token, uid, path -> api.updateProfileAvatar(token, uid, path) },
            createSignedUrl = { token, path -> api.createSignedUrl(token, path, 3600) },
            deleteOwnedStorageObject = { token, uid, pathOrUrl -> api.deleteOwnedStorageObject(token, uid, pathOrUrl) },
            supabaseUrlProvider = { supabaseUrl },
            nowMillis = { 1796553000000L + seq.getAndIncrement() },
            randomId = { "abcd000${seq.get()}" }
        )
    }

    @Test
    fun changingProfilePictureTwice_deletesPreviousAndPreservesNewest() = runBlocking {
        val initialAvatar = "$userId/avatar_1796552321393.jpg"
        val backend = FakeSupabaseBackend(userId, initialAvatar, supabaseUrl)
        val coordinator = buildCoordinator(backend)

        // First change: initialAvatar -> firstNew
        val firstRes = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "photo1.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 4L,
            openStream = { ByteArrayInputStream(byteArrayOf(10, 20, 30, 40)) }
        )
        assertTrue(firstRes.isSuccess)
        val first = firstRes.getOrThrow()
        val firstNewPath = first.profile.avatarUrl!!
        assertNotEquals(initialAvatar, firstNewPath)
        assertTrue(first.previousAvatarDeleted)
        assertNull(first.cleanupWarning)
        assertFalse(backend.storageObjects.containsKey(initialAvatar))
        assertTrue(backend.storageObjects.containsKey(firstNewPath))
        assertEquals(firstNewPath, backend.currentAvatarUrl)

        // Second change: firstNew -> secondNew
        val secondRes = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "photo2.png",
            mimeType = "image/png",
            sizeBytes = 4L,
            openStream = { ByteArrayInputStream(byteArrayOf(50, 60, 70, 80)) }
        )
        assertTrue(secondRes.isSuccess)
        val second = secondRes.getOrThrow()
        val secondNewPath = second.profile.avatarUrl!!
        assertNotEquals(firstNewPath, secondNewPath)
        assertTrue(secondNewPath.endsWith(".png"))
        assertTrue(second.previousAvatarDeleted)
        assertNull(second.cleanupWarning)

        // Verify previous active image was deleted and ONLY the newest image remains
        assertEquals(setOf(secondNewPath), backend.storageObjects.keys)
        assertEquals(secondNewPath, backend.currentAvatarUrl)
    }

    @Test
    fun rapidConcurrentChanges_areSerializedWithZeroOrphansOrRaces() = runBlocking {
        val initialAvatar = "$userId/avatar_initial.jpg"
        val backend = FakeSupabaseBackend(userId, initialAvatar, supabaseUrl).apply {
            uploadDelayMs = 40L
        }
        val coordinator = buildCoordinator(backend)

        val d1 = async {
            coordinator.replaceAvatar(
                sessionProvider = { it(session) },
                fileName = "fast1.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 3L,
                openStream = { ByteArrayInputStream(byteArrayOf(1, 1, 1)) }
            )
        }
        val d2 = async {
            delay(5L)
            coordinator.replaceAvatar(
                sessionProvider = { it(session) },
                fileName = "fast2.jpg",
                mimeType = "image/jpeg",
                sizeBytes = 3L,
                openStream = { ByteArrayInputStream(byteArrayOf(2, 2, 2)) }
            )
        }

        val r1 = d1.await()
        val r2 = d2.await()
        assertTrue(r1.isSuccess)
        assertTrue(r2.isSuccess)

        val activePath = backend.currentAvatarUrl
        assertNotNull(activePath)
        // Exactly ONE object remains in Storage, matching profiles.avatar_url
        assertEquals(setOf(activePath), backend.storageObjects.keys)
    }

    @Test
    fun deleteFailure_keepsNewImageActiveAndReturnsCleanupWarning() = runBlocking {
        val initialAvatar = "$userId/avatar_old.jpg"
        val backend = FakeSupabaseBackend(userId, initialAvatar, supabaseUrl).apply {
            deleteFailureCode = 500
        }
        val coordinator = buildCoordinator(backend)

        val res = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "new.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3L,
            openStream = { ByteArrayInputStream(byteArrayOf(7, 8, 9)) }
        )

        assertTrue(res.isSuccess)
        val result = res.getOrThrow()
        val newPath = result.profile.avatarUrl!!
        assertNotEquals(initialAvatar, newPath)
        assertEquals(newPath, backend.currentAvatarUrl)
        assertTrue(backend.storageObjects.containsKey(newPath))
        assertFalse(result.previousAvatarDeleted)
        assertNotNull(result.cleanupWarning)
        assertTrue(result.cleanupWarning!!.contains("previous image could not be deleted"))
    }

    @Test
    fun dbPatchFailure_preservesOldAvatarAndCleansUpNewlyUploadedObject() = runBlocking {
        val initialAvatar = "$userId/avatar_keep_me.jpg"
        val backend = FakeSupabaseBackend(userId, initialAvatar, supabaseUrl).apply {
            failNextPatch = true
        }
        val coordinator = buildCoordinator(backend)

        val res = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "broken_db.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3L,
            openStream = { ByteArrayInputStream(byteArrayOf(9, 9, 9)) }
        )

        assertTrue(res.isFailure)
        assertEquals(initialAvatar, backend.currentAvatarUrl)
        // Old image preserved AND newly uploaded orphan rolled back!
        assertEquals(setOf(initialAvatar), backend.storageObjects.keys)
    }

    @Test
    fun dbVerificationMismatch_preservesOldAvatarAndCleansUpNewlyUploadedObject() = runBlocking {
        val initialAvatar = "$userId/avatar_keep_me.jpg"
        val backend = FakeSupabaseBackend(userId, initialAvatar, supabaseUrl).apply {
            mismatchPatchUrl = true
        }
        val coordinator = buildCoordinator(backend)

        val res = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "mismatch.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3L,
            openStream = { ByteArrayInputStream(byteArrayOf(4, 5, 6)) }
        )

        assertTrue(res.isFailure)
        assertEquals(initialAvatar, backend.currentAvatarUrl)
        assertEquals(setOf(initialAvatar), backend.storageObjects.keys)
    }

    @Test
    fun uploadFailure_preservesOldImageAndNeverIssuesDeleteOrPatch() = runBlocking {
        val initialAvatar = "$userId/avatar_keep_me.jpg"
        val backend = FakeSupabaseBackend(userId, initialAvatar, supabaseUrl).apply {
            failNextUpload = true
        }
        val coordinator = buildCoordinator(backend)

        val res = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "fail_upload.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3L,
            openStream = { ByteArrayInputStream(byteArrayOf(4, 5, 6)) }
        )

        assertTrue(res.isFailure)
        assertEquals(initialAvatar, backend.currentAvatarUrl)
        assertEquals(setOf(initialAvatar), backend.storageObjects.keys)
        assertTrue(backend.requestLog.none { it.first == "PATCH" || it.first == "DELETE" })
    }

    @Test
    fun foreignUserAvatarInProfile_isNeverDeletedWhenReplacing() = runBlocking {
        val foreignAvatar = "$otherUserId/avatar_foreign.jpg"
        val backend = FakeSupabaseBackend(userId, foreignAvatar, supabaseUrl)
        backend.storageObjects[foreignAvatar] = byteArrayOf(1, 2, 3)
        val coordinator = buildCoordinator(backend)

        val res = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "mine.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3L,
            openStream = { ByteArrayInputStream(byteArrayOf(3, 2, 1)) }
        )

        assertTrue(res.isSuccess)
        val result = res.getOrThrow()
        assertFalse(result.previousAvatarDeleted)
        assertNull(result.cleanupWarning)
        // Foreign user's object untouched and NO DELETE request was sent!
        assertTrue(backend.storageObjects.containsKey(foreignAvatar))
        assertTrue(backend.requestLog.none { it.first == "DELETE" })
    }

    @Test
    fun deleteOwnedStorageObject_handlesSupabase400NoSuchKeyWithoutThrowing() = runBlocking {
        val backend = FakeSupabaseBackend(userId, null, supabaseUrl).apply {
            simulateDelete400NoSuchKey = true
        }
        val api = SupabaseApiClient(
            client = backend.createClient(),
            baseUrlProvider = { supabaseUrl },
            anonKeyProvider = { "test-anon-key" }
        )

        val res = api.deleteOwnedStorageObject(accessToken, userId, "$userId/already_gone.jpg")
        assertTrue(res.isSuccess)
        assertFalse(res.getOrThrow())
    }

    @Test
    fun deleteOwnedStorageObject_blocksCrossUserDeleteBeforeNetworkCall() = runBlocking {
        val networkCalled = AtomicBoolean(false)
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            networkCalled.set(true)
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("{}".toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val api = SupabaseApiClient(
            client = client,
            baseUrlProvider = { supabaseUrl },
            anonKeyProvider = { "test-anon-key" }
        )

        val res = api.deleteOwnedStorageObject(accessToken, userId, "$otherUserId/secret.jpg")
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is SupabaseException)
        assertFalse(networkCalled.get())
    }
}
