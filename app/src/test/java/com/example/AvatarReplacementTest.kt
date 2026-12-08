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
    // StoragePathUtils, avatar_path Ownership & Folder Validation Tests
    // ------------------------------------------------------------------------

    @Test
    fun extractOwnedStoragePath_handlesRelativeAndPublicAndSignedUrls() {
        val expected = "$userId/avatars/1796730153811-IMG_20260427_184257632_HDR.jpg"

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
    fun extractOwnedAvatarFolderPath_acceptsAvatarsFolderAndRejectsLegacyRootPaths() {
        val canonicalWebAvatar = "$userId/avatars/1796730153811-IMG_20260427_184257632_HDR.jpg"
        val legacyRootAvatar = "$userId/avatar_1796733788393_d9b9de36.jpg"

        assertEquals(
            canonicalWebAvatar,
            StoragePathUtils.extractOwnedAvatarFolderPath(
                canonicalWebAvatar,
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedAvatarFolderPath(
                legacyRootAvatar,
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedAvatarFolderPath(
                "$userId/avatars/",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedAvatarFolderPath(
                "$otherUserId/avatars/photo.jpg",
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
                "$otherUserId/avatars/999.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "$supabaseUrl/storage/v1/object/public/kadam-cloud-files/$otherUserId/avatars/999.jpg",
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
                "$supabaseUrl/storage/v1/object/public/other-bucket/$userId/avatars/999.jpg",
                userId,
                supabaseUrl,
                SupabaseConfig.STORAGE_BUCKET
            )
        )
        assertNull(
            StoragePathUtils.extractOwnedStoragePath(
                "$userId/../$otherUserId/avatars/999.jpg",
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

    @Test
    fun userProfile_readsOnlyCanonicalAvatarPathAndIgnoresLegacyAvatarUrl() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(UserProfile::class.java)

        val bothJson = """
            {
              "id": "$userId",
              "email": "user@kadam.cloud",
              "full_name": "Ajay Kadam",
              "avatar_url": "$userId/avatar_1796733788393_d9b9de36.jpg",
              "avatar_path": "$userId/avatars/1796730153811-IMG_20260427_184257632_HDR.jpg"
            }
        """.trimIndent()
        val parsedBoth = adapter.fromJson(bothJson)!!
        assertEquals(
            "$userId/avatars/1796730153811-IMG_20260427_184257632_HDR.jpg",
            parsedBoth.avatarPath
        )

        val onlyLegacyUrlJson = """
            {
              "id": "$userId",
              "email": "user@kadam.cloud",
              "full_name": "Ajay Kadam",
              "avatar_url": "$userId/avatar_1796733788393_d9b9de36.jpg"
            }
        """.trimIndent()
        val parsedLegacyOnly = adapter.fromJson(onlyLegacyUrlJson)!!
        assertNull(parsedLegacyOnly.avatarPath)
    }

    // ------------------------------------------------------------------------
    // End-to-End Coordinator + SupabaseApiClient (Mock OkHttp Supabase Server)
    // ------------------------------------------------------------------------

    private class FakeSupabaseBackend(
        private val userId: String,
        initialAvatarPath: String?,
        private val supabaseUrl: String
    ) {
        private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        private val profileAdapter = moshi.adapter(UserProfile::class.java)

        val storageObjects = linkedMapOf<String, ByteArray>()
        var currentAvatarPath: String? = initialAvatarPath
        val requestLog = mutableListOf<Pair<String, String>>()

        var failNextUpload = false
        var failNextPatch = false
        var mismatchPatchUrl = false
        var deleteFailureCode: Int? = null
        var simulateDelete400NoSuchKey = false
        var uploadDelayMs = 0L

        init {
            if (initialAvatarPath != null && initialAvatarPath.startsWith("$userId/")) {
                storageObjects[initialAvatarPath] = byteArrayOf(1, 2, 3)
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
                            avatarPath = currentAvatarPath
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
                        assertFalse("Android must never write avatar_url", bodyMap?.containsKey("avatar_url") == true)
                        val requestedAvatarPath = bodyMap?.get("avatar_path") as? String
                        if (mismatchPatchUrl) {
                            mismatchPatchUrl = false
                        } else {
                            currentAvatarPath = requestedAvatarPath
                        }
                        val profile = UserProfile(
                            id = userId,
                            email = "user@kadam.cloud",
                            fullName = "Ajay Kadam",
                            avatarPath = currentAvatarPath
                        )
                        jsonResponse(req, 200, "[${profileAdapter.toJson(profile)}]")
                    }

                    // POST /storage/v1/object/sign/kadam-cloud-files/...
                    method == "POST" && path.startsWith("/storage/v1/object/sign/${SupabaseConfig.STORAGE_BUCKET}/") -> {
                        val objPath = path.removePrefix("/storage/v1/object/sign/${SupabaseConfig.STORAGE_BUCKET}/")
                        jsonResponse(
                            req,
                            200,
                            """{"signedURL":"/object/sign/${SupabaseConfig.STORAGE_BUCKET}/$objPath?token=signed_${objPath.hashCode()}"}"""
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
    fun existingWebAvatar_isFetchedAndSignedWithoutUploadingDuplicates() = runBlocking {
        val webAvatarPath = "$userId/avatars/1796730153811-IMG_20260427_184257632_HDR.jpg"
        val legacyAndroidPath = "$userId/avatar_1796733788393_d9b9de36.jpg"
        val backend = FakeSupabaseBackend(userId, webAvatarPath, supabaseUrl).apply {
            storageObjects[legacyAndroidPath] = byteArrayOf(9, 8, 7)
        }
        val api = SupabaseApiClient(
            client = backend.createClient(),
            baseUrlProvider = { supabaseUrl },
            anonKeyProvider = { "test-anon-key" }
        )

        val profile = api.fetchProfile(accessToken, userId).getOrThrow()!!
        assertEquals(webAvatarPath, profile.avatarPath)

        val ownedPath = StoragePathUtils.extractOwnedStoragePath(
            rawValue = profile.avatarPath,
            authenticatedUserId = userId,
            supabaseUrl = supabaseUrl,
            bucket = SupabaseConfig.STORAGE_BUCKET
        )!!
        assertEquals(webAvatarPath, ownedPath)

        val signedUrl = api.createSignedUrl(accessToken, ownedPath, 3600).getOrThrow()
        assertTrue(signedUrl.contains("/storage/v1/object/sign/${SupabaseConfig.STORAGE_BUCKET}/$webAvatarPath"))
        // No uploads or deletes issued just to read & display the existing Web avatar
        assertTrue(backend.requestLog.none { (method, p) ->
            method == "DELETE" || (method == "POST" && !p.startsWith("/storage/v1/object/sign/"))
        })
        assertTrue(backend.storageObjects.containsKey(webAvatarPath))
        assertTrue(backend.storageObjects.containsKey(legacyAndroidPath))
    }

    @Test
    fun changingProfilePictureTwice_uploadsToAvatarsFolderDeletesPreviousAndPreservesNewest() = runBlocking {
        val initialAvatar = "$userId/avatars/1796730153811-IMG_20260427_184257632_HDR.jpg"
        val legacyRootAvatar = "$userId/avatar_1796733788393_d9b9de36.jpg"
        val backend = FakeSupabaseBackend(userId, initialAvatar, supabaseUrl).apply {
            storageObjects[legacyRootAvatar] = byteArrayOf(9, 9, 9)
        }
        val coordinator = buildCoordinator(backend)

        // First change: initialAvatar -> firstNew (inside avatars/)
        val firstRes = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "photo1.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 4L,
            openStream = { ByteArrayInputStream(byteArrayOf(10, 20, 30, 40)) }
        )
        assertTrue(firstRes.isSuccess)
        val first = firstRes.getOrThrow()
        val firstNewPath = first.profile.avatarPath!!
        assertTrue(firstNewPath.startsWith("$userId/avatars/"))
        assertFalse(firstNewPath.startsWith("$userId/avatar_"))
        assertNotEquals(initialAvatar, firstNewPath)
        assertTrue(first.previousAvatarDeleted)
        assertNull(first.cleanupWarning)
        assertFalse(backend.storageObjects.containsKey(initialAvatar))
        assertTrue(backend.storageObjects.containsKey(firstNewPath))
        assertEquals(firstNewPath, backend.currentAvatarPath)
        // Legacy root avatar is left untouched until user approves deletion
        assertTrue(backend.storageObjects.containsKey(legacyRootAvatar))

        // Second change: firstNew -> secondNew (inside avatars/)
        val secondRes = coordinator.replaceAvatar(
            sessionProvider = { it(session) },
            fileName = "photo2.png",
            mimeType = "image/png",
            sizeBytes = 4L,
            openStream = { ByteArrayInputStream(byteArrayOf(50, 60, 70, 80)) }
        )
        assertTrue(secondRes.isSuccess)
        val second = secondRes.getOrThrow()
        val secondNewPath = second.profile.avatarPath!!
        assertTrue(secondNewPath.startsWith("$userId/avatars/"))
        assertFalse(secondNewPath.startsWith("$userId/avatar_"))
        assertNotEquals(firstNewPath, secondNewPath)
        assertTrue(secondNewPath.endsWith(".png"))
        assertTrue(second.previousAvatarDeleted)
        assertNull(second.cleanupWarning)

        // Verify previous active image in avatars/ was deleted and ONLY newest + untouched legacy object remain
        assertEquals(setOf(secondNewPath, legacyRootAvatar), backend.storageObjects.keys)
        assertEquals(secondNewPath, backend.currentAvatarPath)
    }

    @Test
    fun rapidConcurrentChanges_areSerializedWithZeroOrphansOrRaces() = runBlocking {
        val initialAvatar = "$userId/avatars/initial.jpg"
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

        val activePath = backend.currentAvatarPath
        assertNotNull(activePath)
        assertTrue(activePath!!.startsWith("$userId/avatars/"))
        // Exactly ONE object remains in Storage, matching profiles.avatar_path
        assertEquals(setOf(activePath), backend.storageObjects.keys)
    }

    @Test
    fun deleteFailure_keepsNewImageActiveAndReturnsCleanupWarning() = runBlocking {
        val initialAvatar = "$userId/avatars/old.jpg"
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
        val newPath = result.profile.avatarPath!!
        assertTrue(newPath.startsWith("$userId/avatars/"))
        assertNotEquals(initialAvatar, newPath)
        assertEquals(newPath, backend.currentAvatarPath)
        assertTrue(backend.storageObjects.containsKey(newPath))
        assertFalse(result.previousAvatarDeleted)
        assertNotNull(result.cleanupWarning)
        assertTrue(result.cleanupWarning!!.contains("previous image could not be deleted"))
    }

    @Test
    fun dbPatchFailure_preservesOldAvatarAndCleansUpNewlyUploadedObject() = runBlocking {
        val initialAvatar = "$userId/avatars/keep_me.jpg"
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
        assertEquals(initialAvatar, backend.currentAvatarPath)
        // Old image preserved AND newly uploaded orphan rolled back!
        assertEquals(setOf(initialAvatar), backend.storageObjects.keys)
    }

    @Test
    fun dbVerificationMismatch_preservesOldAvatarAndCleansUpNewlyUploadedObject() = runBlocking {
        val initialAvatar = "$userId/avatars/keep_me.jpg"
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
        assertEquals(initialAvatar, backend.currentAvatarPath)
        assertEquals(setOf(initialAvatar), backend.storageObjects.keys)
    }

    @Test
    fun uploadFailure_preservesOldImageAndNeverIssuesDeleteOrPatch() = runBlocking {
        val initialAvatar = "$userId/avatars/keep_me.jpg"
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
        assertEquals(initialAvatar, backend.currentAvatarPath)
        assertEquals(setOf(initialAvatar), backend.storageObjects.keys)
        assertTrue(backend.requestLog.none { it.first == "PATCH" || it.first == "DELETE" })
    }

    @Test
    fun foreignUserAvatarInProfile_isNeverDeletedWhenReplacing() = runBlocking {
        val foreignAvatar = "$otherUserId/avatars/foreign.jpg"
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
        assertTrue(result.profile.avatarPath!!.startsWith("$userId/avatars/"))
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

        val res = api.deleteOwnedStorageObject(accessToken, userId, "$userId/avatars/already_gone.jpg")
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

        val res = api.deleteOwnedStorageObject(accessToken, userId, "$otherUserId/avatars/secret.jpg")
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is SupabaseException)
        assertFalse(networkCalled.get())
    }
}
