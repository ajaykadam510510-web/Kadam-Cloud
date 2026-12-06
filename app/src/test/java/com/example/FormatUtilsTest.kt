package com.example

import com.example.data.remote.SupabaseConfig
import com.example.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun formatBytes_formatsExpectedUnits() {
        assertEquals("0 B", FormatUtils.formatBytes(0L))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("1.00 MB", FormatUtils.formatBytes(1024L * 1024L))
        assertEquals("20.00 GB", FormatUtils.formatBytes(21_474_836_480L))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:00", FormatUtils.formatDuration(null))
        assertEquals("3:24", FormatUtils.formatDuration(204))
        assertEquals("1:01:05", FormatUtils.formatDuration(3665))
    }

    @Test
    fun formatDayMonthYearHeader_formatsDayMonthYear() {
        assertEquals("August 29 2026", FormatUtils.formatDayMonthYearHeader("2026-08-29T10:00:00Z"))
    }

    @Test
    fun inferCategory_mapsMimeAndExtensions() {
        assertEquals("image", FormatUtils.inferCategory("image/jpeg", "photo.jpg"))
        assertEquals("video", FormatUtils.inferCategory("video/mp4", "video.mp4"))
        assertEquals("audio", FormatUtils.inferCategory("audio/mpeg", "song.mp3"))
        assertEquals("document", FormatUtils.inferCategory("application/pdf", "report.pdf"))
        assertEquals("other", FormatUtils.inferCategory("application/octet-stream", "archive.bin"))
    }

    @Test
    fun normalizeSupabaseUrl_acceptsProjectIdHostOrFullUrl() {
        assertEquals(
            "https://ptwlvtjvmudisxauolzl.supabase.co",
            SupabaseConfig.normalizeSupabaseUrl("ptwlvtjvmudisxauolzl")
        )
        assertEquals(
            "https://ptwlvtjvmudisxauolzl.supabase.co",
            SupabaseConfig.normalizeSupabaseUrl("ptwlvtjvmudisxauolzl.supabase.co")
        )
        assertEquals(
            "https://ptwlvtjvmudisxauolzl.supabase.co",
            SupabaseConfig.normalizeSupabaseUrl("https://ptwlvtjvmudisxauolzl.supabase.co/")
        )
        assertEquals("", SupabaseConfig.normalizeSupabaseUrl("https://your-project-id.supabase.co"))
    }
}
