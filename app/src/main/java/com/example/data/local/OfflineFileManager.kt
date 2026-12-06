package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class OfflineFileManager(private val context: Context) {

    private val offlineDir: File
        get() = File(context.filesDir, "offline").apply { if (!exists()) mkdirs() }

    private val cachePreviewDir: File
        get() = File(context.cacheDir, "previews").apply { if (!exists()) mkdirs() }

    private val debrisDir: File
        get() = File(context.filesDir, ".debris").apply { if (!exists()) mkdirs() }

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "file" }

    fun getOfflineFile(fileId: String, fileName: String): File {
        val safeId = sanitizeFileName(fileId)
        val safeName = sanitizeFileName(fileName)
        val target = File(offlineDir, "${safeId}_$safeName")
        val baseCanonical = offlineDir.canonicalPath + File.separator
        require(target.canonicalPath.startsWith(baseCanonical)) {
            "Invalid offline file path"
        }
        return target
    }

    fun getTempPreviewFile(fileId: String, fileName: String): File {
        val safeId = sanitizeFileName(fileId)
        val safeName = sanitizeFileName(fileName)
        val target = File(cachePreviewDir, "${safeId}_$safeName")
        val baseCanonical = cachePreviewDir.canonicalPath + File.separator
        require(target.canonicalPath.startsWith(baseCanonical)) {
            "Invalid cache preview path"
        }
        return target
    }

    fun isFileDownloadedOffline(fileId: String, fileName: String): Boolean {
        val file = getOfflineFile(fileId, fileName)
        return file.exists() && file.length() > 0L
    }

    fun removeOfflineFile(fileId: String, fileName: String) {
        val file = getOfflineFile(fileId, fileName)
        if (file.exists()) {
            file.delete()
        }
    }

    fun getContentUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun totalOfflineBytes(): Long {
        return offlineDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun totalDebrisCacheBytes(): Long {
        val previewBytes = cachePreviewDir.listFiles()?.sumOf { it.length() } ?: 0L
        val debrisBytes = debrisDir.listFiles()?.sumOf { it.length() } ?: 0L
        val scanCacheBytes = context.cacheDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("scan_") }
            ?.sumOf { it.length() } ?: 0L
        return previewBytes + debrisBytes + scanCacheBytes
    }

    fun clearPreviewCache() {
        cachePreviewDir.listFiles()?.forEach { it.delete() }
    }

    fun clearDebrisCache() {
        cachePreviewDir.listFiles()?.forEach { it.delete() }
        debrisDir.listFiles()?.forEach { it.delete() }
        context.cacheDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("scan_") }
            ?.forEach { it.delete() }
    }
}
