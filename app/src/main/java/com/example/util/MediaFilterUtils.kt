package com.example.util

import com.example.data.model.CloudFile
import com.example.data.model.SortDirection

enum class VideoDurationFilter(val label: String) {
    ALL("All durations"),
    UNDER_1_MIN("Under 1 min"),
    ONE_TO_FIVE_MIN("1–5 min"),
    OVER_5_MIN("Over 5 min")
}

enum class VideoSortField(val label: String) {
    NAME("Name"),
    DATE("Date"),
    SIZE("Size"),
    DURATION("Duration")
}

object MediaFilterUtils {

    const val LOCATION_ALL = "__ALL__"
    const val LOCATION_ROOT = "__ROOT__"

    fun filterVideos(
        videos: List<CloudFile>,
        locationKey: String,
        durationFilter: VideoDurationFilter
    ): List<CloudFile> {
        return videos.filter { video ->
            val matchesLocation = when (locationKey) {
                LOCATION_ALL -> true
                LOCATION_ROOT -> video.folderId == null
                else -> video.folderId == locationKey
            }
            if (!matchesLocation) return@filter false

            val sec = video.durationSeconds ?: 0
            when (durationFilter) {
                VideoDurationFilter.ALL -> true
                VideoDurationFilter.UNDER_1_MIN -> sec in 0..59
                VideoDurationFilter.ONE_TO_FIVE_MIN -> sec in 60..300
                VideoDurationFilter.OVER_5_MIN -> sec > 300
            }
        }
    }

    fun sortVideos(
        videos: List<CloudFile>,
        sortField: VideoSortField,
        direction: SortDirection
    ): List<CloudFile> {
        val comparator: Comparator<CloudFile> = when (sortField) {
            VideoSortField.NAME -> compareBy { it.name.lowercase() }
            VideoSortField.DATE -> compareBy { it.updatedAt.ifBlank { it.createdAt } }
            VideoSortField.SIZE -> compareBy { it.sizeBytes }
            VideoSortField.DURATION -> compareBy { it.durationSeconds ?: 0 }
        }
        return if (direction == SortDirection.ASC) {
            videos.sortedWith(comparator)
        } else {
            videos.sortedWith(comparator.reversed())
        }
    }
}
