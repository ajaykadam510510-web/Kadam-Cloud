package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.log10
import kotlin.math.pow

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups >= 2) {
            String.format(Locale.US, "%.2f %s", value, units[digitGroups])
        } else {
            String.format(Locale.US, "%.0f %s", value, units[digitGroups])
        }
    }

    fun formatDuration(seconds: Int?): String {
        if (seconds == null || seconds <= 0) return "0:00"
        val mins = seconds / 60
        val secs = seconds % 60
        val hrs = mins / 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins % 60, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun inferCategory(mimeType: String, fileName: String): String {
        val lowerMime = mimeType.lowercase(Locale.US)
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return when {
            lowerMime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic") -> "image"
            lowerMime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "3gp") -> "video"
            lowerMime.startsWith("audio/") || ext in setOf("mp3", "wav", "m4a", "aac", "ogg", "flac") -> "audio"
            lowerMime.contains("pdf") || lowerMime.startsWith("text/") ||
                ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "md") -> "document"
            else -> "other"
        }
    }

    fun parseIsoDate(iso: String?): Date? {
        if (iso.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                return sdf.parse(iso)
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun formatShortDate(iso: String?): String {
        val date = parseIsoDate(iso) ?: return ""
        return SimpleDateFormat("MMM dd, yyyy", Locale.US).format(date)
    }

    fun formatDateTime(iso: String?): String {
        val date = parseIsoDate(iso) ?: return ""
        return SimpleDateFormat("d MMM yyyy, HH:mm", Locale.US).format(date)
    }

    fun formatMonthYearHeader(iso: String?): String {
        val date = parseIsoDate(iso) ?: return "Recent"
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(date)
    }

    fun formatDayMonthYearHeader(iso: String?): String {
        val date = parseIsoDate(iso) ?: return "Recent"
        return SimpleDateFormat("MMMM d yyyy", Locale.US).format(date)
    }

    fun formatYearHeader(iso: String?): String {
        val date = parseIsoDate(iso) ?: return "Recent"
        return SimpleDateFormat("yyyy", Locale.US).format(date)
    }

    fun currentIsoUtc(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date())
    }

    fun futureIsoUtc(daysFromNow: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val future = Date(System.currentTimeMillis() + daysFromNow * 24L * 60L * 60L * 1000L)
        return sdf.format(future)
    }
}
