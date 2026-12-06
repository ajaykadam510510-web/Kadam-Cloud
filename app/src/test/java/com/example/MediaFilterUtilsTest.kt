package com.example

import com.example.data.model.CloudFile
import com.example.data.model.SortDirection
import com.example.util.FormatUtils
import com.example.util.MediaFilterUtils
import com.example.util.VideoDurationFilter
import com.example.util.VideoSortField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaFilterUtilsTest {

    private fun sampleVideo(
        id: String,
        name: String,
        folderId: String? = null,
        durationSeconds: Int? = null,
        sizeBytes: Long = 1_000_000L,
        updatedAt: String = "2026-05-05T09:06:55Z"
    ) = CloudFile(
        id = id,
        userId = "user-1",
        folderId = folderId,
        name = name,
        storagePath = "user-1/$name",
        mimeType = "video/mp4",
        sizeBytes = sizeBytes,
        category = "video",
        durationSeconds = durationSeconds,
        createdAt = updatedAt,
        updatedAt = updatedAt
    )

    @Test
    fun filterVideos_filtersByLocationAndDuration() {
        val videos = listOf(
            sampleVideo("1", "short_root.mp4", folderId = null, durationSeconds = 8),
            sampleVideo("2", "medium_work.mp4", folderId = "f1", durationSeconds = 120),
            sampleVideo("3", "long_work.mp4", folderId = "f1", durationSeconds = 420)
        )

        val rootOnly = MediaFilterUtils.filterVideos(videos, MediaFilterUtils.LOCATION_ROOT, VideoDurationFilter.ALL)
        assertEquals(listOf("1"), rootOnly.map { it.id })

        val folderUnderMin = MediaFilterUtils.filterVideos(videos, "f1", VideoDurationFilter.UNDER_1_MIN)
        assertTrue(folderUnderMin.isEmpty())

        val folderMid = MediaFilterUtils.filterVideos(videos, "f1", VideoDurationFilter.ONE_TO_FIVE_MIN)
        assertEquals(listOf("2"), folderMid.map { it.id })

        val overFive = MediaFilterUtils.filterVideos(videos, MediaFilterUtils.LOCATION_ALL, VideoDurationFilter.OVER_5_MIN)
        assertEquals(listOf("3"), overFive.map { it.id })
    }

    @Test
    fun sortVideos_sortsByNameSizeAndDuration() {
        val videos = listOf(
            sampleVideo("1", "b_clip.mp4", sizeBytes = 300, durationSeconds = 40),
            sampleVideo("2", "a_clip.mp4", sizeBytes = 100, durationSeconds = 120),
            sampleVideo("3", "c_clip.mp4", sizeBytes = 200, durationSeconds = 10)
        )

        assertEquals(
            listOf("2", "1", "3"),
            MediaFilterUtils.sortVideos(videos, VideoSortField.NAME, SortDirection.ASC).map { it.id }
        )
        assertEquals(
            listOf("1", "3", "2"),
            MediaFilterUtils.sortVideos(videos, VideoSortField.SIZE, SortDirection.DESC).map { it.id }
        )
        assertEquals(
            listOf("3", "1", "2"),
            MediaFilterUtils.sortVideos(videos, VideoSortField.DURATION, SortDirection.ASC).map { it.id }
        )
    }

    @Test
    fun formatDateTime_formatsIsoTimestamp() {
        val formatted = FormatUtils.formatDateTime("2025-05-05T09:06:55Z")
        assertTrue(formatted.contains("May 2025"))
    }
}
