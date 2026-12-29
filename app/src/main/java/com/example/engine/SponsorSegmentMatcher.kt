package com.example.engine

import com.example.data.SponsorCategory
import com.example.data.SponsorSegment

object SponsorSegmentMatcher {

    fun findActiveSegment(
        segments: List<SponsorSegment>,
        positionMs: Long,
        enabledCategories: Set<SponsorCategory>,
        minDurationMs: Long,
        recentlySkippedUuids: Set<String>
    ): SponsorSegment? {
        if (positionMs < 0L || segments.isEmpty()) return null
        return segments.firstOrNull { segment ->
            segment.category in enabledCategories &&
                segment.uuid !in recentlySkippedUuids &&
                segment.durationMs >= minDurationMs &&
                positionMs >= segment.startMs &&
                positionMs < (segment.endMs - 400L).coerceAtLeast(segment.startMs + 200L)
        }
    }
}
