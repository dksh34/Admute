package com.example

import com.example.data.DetectionRuleEntity
import com.example.data.MatchField
import com.example.data.MediaSourceApp
import com.example.data.MuteBeatRepository
import com.example.data.TrackSnapshot
import com.example.engine.AdDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdDetectorTest {

    private val defaultRules = MuteBeatRepository.defaultBuiltInRules()

    @Test
    fun detectsAdvertisementTitle() {
        val track = TrackSnapshot(
            packageName = "com.spotify.music",
            title = "Advertisement",
            artist = "Spotify",
            album = ""
        )
        val result = AdDetector.evaluate(track, defaultRules, strictShortClipDetection = false)
        assertTrue(result.isAd)
    }

    @Test
    fun detectsBrandPlaceholderWithEmptyArtistAndAlbum() {
        val track = TrackSnapshot(
            packageName = "com.spotify.music",
            title = "Spotify",
            artist = "",
            album = ""
        )
        val result = AdDetector.evaluate(track, defaultRules, strictShortClipDetection = false)
        assertTrue(result.isAd)
    }

    @Test
    fun allowsNormalMusicTrack() {
        val track = TrackSnapshot(
            packageName = "com.spotify.music",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            durationMs = 243_000L
        )
        val result = AdDetector.evaluate(track, defaultRules, strictShortClipDetection = true)
        assertFalse(result.isAd)
    }

    @Test
    fun respectsCustomUserRule() {
        val customRules = defaultRules + DetectionRuleEntity(
            pattern = "Local Dealership",
            matchField = MatchField.TITLE,
            isEnabled = true,
            isBuiltIn = false
        )
        val track = TrackSnapshot(
            packageName = "com.spotify.music",
            title = "Summer Sale at Local Dealership",
            artist = "Promo",
            album = ""
        )
        val result = AdDetector.evaluate(track, customRules, strictShortClipDetection = false)
        assertTrue(result.isAd)
    }

    @Test
    fun flagsShortClipOnlyWhenStrictEnabled() {
        val track = TrackSnapshot(
            packageName = "com.spotify.music",
            title = "Special Offer",
            artist = "",
            album = "",
            durationMs = 25_000L
        )
        assertFalse(AdDetector.evaluate(track, defaultRules, strictShortClipDetection = false).isAd)
        assertTrue(AdDetector.evaluate(track, defaultRules, strictShortClipDetection = true).isAd)
    }

    @Test
    fun detectsYouTubeSkipButtonByResourceId() {
        val signal = AdDetector.evaluateYouTubeOverlay(
            viewIds = listOf("com.google.android.youtube:id/skip_ad_button"),
            texts = listOf("Skip")
        )
        assertTrue(signal.isAdVisible)
        assertTrue(signal.isSkipButtonAvailable)
    }

    @Test
    fun detectsYouTubeSponsoredAdBeforeSkipCountdownCompletes() {
        val signal = AdDetector.evaluateYouTubeOverlay(
            viewIds = listOf("com.google.android.youtube:id/ad_progress_text"),
            texts = listOf("Sponsored", "Ad 1 of 2 · 0:14")
        )
        assertTrue(signal.isAdVisible)
        assertFalse(signal.isSkipButtonAvailable)
    }

    @Test
    fun ignoresGenericSkipButtonWithoutAdContext() {
        val signal = AdDetector.evaluateYouTubeOverlay(
            viewIds = listOf("com.google.android.youtube:id/dialog_button"),
            texts = listOf("Skip", "Set up later")
        )
        assertFalse(signal.isAdVisible)
        assertFalse(signal.isSkipButtonAvailable)
    }

    @Test
    fun mapsSourceAppsCorrectly() {
        assertEquals(MediaSourceApp.SPOTIFY, AdDetector.detectSourceApp("com.spotify.music"))
        assertEquals(MediaSourceApp.YOUTUBE, AdDetector.detectSourceApp("com.google.android.youtube"))
        assertEquals(
            MediaSourceApp.YOUTUBE_MUSIC,
            AdDetector.detectSourceApp("com.google.android.apps.youtube.music")
        )
    }
}
