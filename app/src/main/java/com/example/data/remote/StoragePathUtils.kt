package com.example.data.remote

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Safely parses and validates Supabase Storage paths and URLs for user-owned objects.
 * Prevents path traversal, cross-bucket deletion, external URL deletion, and cross-user deletion.
 */
object StoragePathUtils {

    private val STORAGE_OBJECT_PREFIXES = listOf(
        "/storage/v1/object/public/",
        "/storage/v1/object/sign/",
        "/storage/v1/object/authenticated/",
        "/storage/v1/object/"
    )

    /**
     * Extracts a clean `<userId>/<object...>` path from a raw `avatar_path` or `storage_path`
     * value (relative path or Supabase Storage URL) ONLY if it belongs to [bucket] and its first
     * folder segment equals [authenticatedUserId]. Returns `null` if invalid, external,
     * another bucket, or another user's path.
     */
    fun extractOwnedStoragePath(
        rawValue: String?,
        authenticatedUserId: String,
        supabaseUrl: String = SupabaseConfig.url,
        bucket: String = SupabaseConfig.STORAGE_BUCKET
    ): String? {
        val candidate = extractBucketObjectPath(rawValue, supabaseUrl, bucket) ?: return null
        val segments = candidate.split("/").filter { it.isNotEmpty() }
        if (segments.size < 2) return null

        val ownerSegment = segments.first()
        val expectedOwner = authenticatedUserId.trim()
        if (expectedOwner.isEmpty() || ownerSegment != expectedOwner) {
            return null
        }
        return segments.joinToString("/")
    }

    /**
     * Validates that [rawValue] resolves to `<authenticatedUserId>/avatars/<filename>` inside
     * [bucket], returning the normalized relative storage path or `null` otherwise.
     */
    fun extractOwnedAvatarFolderPath(
        rawValue: String?,
        authenticatedUserId: String,
        supabaseUrl: String = SupabaseConfig.url,
        bucket: String = SupabaseConfig.STORAGE_BUCKET
    ): String? {
        val owned = extractOwnedStoragePath(rawValue, authenticatedUserId, supabaseUrl, bucket) ?: return null
        val expectedPrefix = "${authenticatedUserId.trim()}/avatars/"
        if (!owned.startsWith(expectedPrefix)) return null
        val filePart = owned.removePrefix(expectedPrefix)
        return if (filePart.isNotEmpty()) owned else null
    }

    /**
     * Extracts `<owner>/<object...>` within [bucket] from either a relative storage path or a
     * Supabase Storage URL on [supabaseUrl]. Does not verify owner equality.
     */
    fun extractBucketObjectPath(
        rawValue: String?,
        supabaseUrl: String = SupabaseConfig.url,
        bucket: String = SupabaseConfig.STORAGE_BUCKET
    ): String? {
        val trimmed = rawValue?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.contains("\\")) return null

        var relativePath: String? = null
        var isUrlEncoded = false

        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            val parsedUri = runCatching { URI(trimmed) }.getOrNull() ?: return null
            val configuredHost = runCatching { URI(supabaseUrl).host }.getOrNull()?.lowercase()
            val uriHost = parsedUri.host?.lowercase() ?: return null
            if (configuredHost.isNullOrBlank() || uriHost != configuredHost) {
                return null
            }
            val rawPath = parsedUri.rawPath ?: return null
            relativePath = stripStoragePrefixAndBucket(rawPath, bucket) ?: return null
            isUrlEncoded = true
        } else {
            val withoutQuery = trimmed.substringBefore('?').substringBefore('#')
            val fromStoragePrefix = stripStoragePrefixAndBucket(withoutQuery, bucket)
            if (fromStoragePrefix != null) {
                relativePath = fromStoragePrefix
                isUrlEncoded = true
            } else {
                var clean = withoutQuery.trimStart('/')
                val bucketPrefix = "$bucket/"
                if (clean.startsWith(bucketPrefix)) {
                    clean = clean.removePrefix(bucketPrefix)
                }
                relativePath = clean
                isUrlEncoded = false
            }
        }

        val normalized = if (isUrlEncoded) {
            decodePercentEncodedSegments(relativePath) ?: return null
        } else {
            relativePath.trimStart('/')
        }
        val segments = normalized.split("/")
        if (segments.any { it.isEmpty() || it == "." || it == ".." || it.contains("\\") }) {
            return null
        }
        if (segments.size < 2) return null
        return segments.joinToString("/")
    }

    private fun stripStoragePrefixAndBucket(rawPath: String, bucket: String): String? {
        val normalized = if (rawPath.startsWith("/")) rawPath else "/$rawPath"
        val matchedPrefix = STORAGE_OBJECT_PREFIXES.firstOrNull { normalized.startsWith(it) } ?: return null
        val afterPrefix = normalized.removePrefix(matchedPrefix)
        val bucketPrefix = "$bucket/"
        if (!afterPrefix.startsWith(bucketPrefix)) return null
        return afterPrefix.removePrefix(bucketPrefix)
    }

    private fun decodePercentEncodedSegments(path: String): String? {
        val rawSegments = path.trimStart('/').split("/")
        val decodedSegments = ArrayList<String>(rawSegments.size)
        for (segment in rawSegments) {
            // Preserve '+' as literal '+' in URL paths (avoid form-urlencoded '+' -> space conversion)
            val safePlus = segment.replace("+", "%2B")
            val decoded = runCatching {
                URLDecoder.decode(safePlus, StandardCharsets.UTF_8.name())
            }.getOrNull() ?: return null
            if (decoded.contains("/")) return null
            decodedSegments.add(decoded)
        }
        return decodedSegments.joinToString("/")
    }
}
