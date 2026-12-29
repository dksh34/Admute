package com.example

import com.example.data.SponsorCategory
import com.example.data.SponsorSegment
import com.example.engine.SponsorBlockClient
import com.example.engine.SponsorSegmentMatcher
import com.example.engine.YouTubeUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SponsorBlockTest {

    @Test
    fun extractsVideoIdFromCommonYouTubeUrls() {
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.extractVideoId("https://youtu.be/dQw4w9WgXcQ?t=42"))
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.extractVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.extractVideoId("https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=RD1"))
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.extractVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", YouTubeUrlParser.extractVideoId("dQw4w9WgXcQ"))
        assertNull(YouTubeUrlParser.extractVideoId("https://example.com/not-youtube"))
    }

    @Test
    fun computesFourCharSha256Prefix() {
        val prefix = SponsorBlockClient.sha256Prefix("dQw4w9WgXcQ", 4)
        assertEquals(4, prefix.length)
        assertTrue(prefix.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun parsesAndSortsMatchingVideoSegmentsOnly() {
        val json = """
            [
              {
                "videoID": "otherVideo1",
                "segments": [
                  { "UUID": "u0", "category": "sponsor", "actionType": "skip", "segment": [10.0, 20.0], "videoDuration": 120.0 }
                ]
              },
              {
                "videoID": "targetVid11",
                "segments": [
                  { "UUID": "u2", "category": "outro", "actionType": "skip", "segment": [100.0, 118.0], "videoDuration": 120.0 },
                  { "UUID": "u1", "category": "sponsor", "actionType": "skip", "segment": [12.5, 42.0], "videoDuration": 120.0 }
                ]
              }
            ]
        """.trimIndent()

        val result = SponsorBlockClient.parseHashPrefixResponse(json, "targetVid11")
        assertEquals(2, result.size)
        assertEquals("u1", result[0].uuid)
        assertEquals(SponsorCategory.SPONSOR, result[0].category)
        assertEquals(12_500L, result[0].startMs)
        assertEquals(42_000L, result[0].endMs)
        assertEquals("u2", result[1].uuid)
    }

    @Test
    fun matcherRespectsCategoriesDurationAndCooldown() {
        val sponsor = SponsorSegment(
            uuid = "s1",
            category = SponsorCategory.SPONSOR,
            apiActionType = "skip",
            startMs = 10_000L,
            endMs = 30_000L,
            videoDurationMs = 120_000L
        )
        val filler = SponsorSegment(
            uuid = "f1",
            category = SponsorCategory.FILLER,
            apiActionType = "skip",
            startMs = 40_000L,
            endMs = 43_000L,
            videoDurationMs = 120_000L
        )
        val list = listOf(sponsor, filler)

        // Matches sponsor inside interval
        assertEquals(
            sponsor,
            SponsorSegmentMatcher.findActiveSegment(
                segments = list,
                positionMs = 15_000L,
                enabledCategories = setOf(SponsorCategory.SPONSOR),
                minDurationMs = 5_000L,
                recentlySkippedUuids = emptySet()
            )
        )

        // Skips UUID already in cooldown
        assertNull(
            SponsorSegmentMatcher.findActiveSegment(
                segments = list,
                positionMs = 15_000L,
                enabledCategories = setOf(SponsorCategory.SPONSOR),
                minDurationMs = 0L,
                recentlySkippedUuids = setOf("s1")
            )
        )

        // Ignores short filler when min duration > 3s
        assertNull(
            SponsorSegmentMatcher.findActiveSegment(
                segments = list,
                positionMs = 41_000L,
                enabledCategories = setOf(SponsorCategory.FILLER),
                minDurationMs = 5_000L,
                recentlySkippedUuids = emptySet()
            )
        )
    }
}
