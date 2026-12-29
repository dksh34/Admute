package com.example.engine

import com.example.data.AdDetectionResult
import com.example.data.DetectionRuleEntity
import com.example.data.MatchField
import com.example.data.MediaSourceApp
import com.example.data.TrackSnapshot
import com.example.data.YouTubeAdSignal

object AdDetector {

    private val SPOTIFY_PACKAGES = setOf(
        "com.spotify.music",
        "com.spotify.lite"
    )

    const val YOUTUBE_PACKAGE = "com.google.android.youtube"
    const val YOUTUBE_MUSIC_PACKAGE = "com.google.android.apps.youtube.music"

    private val SUPPORTED_PACKAGES = SPOTIFY_PACKAGES + setOf(
        YOUTUBE_PACKAGE,
        YOUTUBE_MUSIC_PACKAGE
    )

    val YOUTUBE_SKIP_VIEW_IDS = setOf(
        "skip_ad_button",
        "skip_ad_button_text",
        "modern_skip_ad_text",
        "skip_ad_button_container",
        "ad_skip_button"
    )

    val YOUTUBE_AD_INDICATOR_VIEW_IDS = setOf(
        "ad_progress_text",
        "ad_badge",
        "ad_info_button",
        "ad_cta_button",
        "player_ad_badge",
        "ad_overlay",
        "ad_attribution"
    )

    val YOUTUBE_SKIP_TEXTS = setOf(
        "skip",
        "skip ad",
        "skip ads",
        "skip video",
        "saltar",
        "saltar anuncio",
        "omitir",
        "omitir anuncio",
        "überspringen",
        "ignorer",
        "ignorer l'annonce",
        "salta",
        "salta annuncio",
        "pular",
        "pular anúncio",
        "건너뛰기",
        "スキップ",
        "跳过"
    )

    private val YOUTUBE_AD_TEXT_MARKERS = listOf(
        "sponsored",
        "ad ·",
        "ad •",
        "ad 1 of",
        "ad 2 of",
        "my ad center",
        "why this ad",
        "skip in ",
        "video will play after ad",
        "visit advertiser"
    )

    private val EXACT_BRAND_AD_TITLES = setOf(
        "spotify",
        "youtube",
        "youtube music",
        "advertisement",
        "ad",
        "audio ad",
        "reklama",
        "reklam",
        "anúncio",
        "anuncio",
        "werbung",
        "publicité",
        "pubblicità",
        "광고",
        "広告"
    )

    fun isSupportedPackage(packageName: String): Boolean = packageName in SUPPORTED_PACKAGES

    fun isSpotifyPackage(packageName: String): Boolean = packageName in SPOTIFY_PACKAGES

    fun isYouTubePackage(packageName: String): Boolean =
        packageName == YOUTUBE_PACKAGE || packageName == YOUTUBE_MUSIC_PACKAGE

    fun detectSourceApp(packageName: String): MediaSourceApp? = when (packageName) {
        in SPOTIFY_PACKAGES -> MediaSourceApp.SPOTIFY
        YOUTUBE_PACKAGE -> MediaSourceApp.YOUTUBE
        YOUTUBE_MUSIC_PACKAGE -> MediaSourceApp.YOUTUBE_MUSIC
        else -> null
    }

    fun isSkipButtonText(rawText: String): Boolean {
        val normalized = rawText.trim().lowercase()
        return normalized in YOUTUBE_SKIP_TEXTS
    }

    fun isKnownSkipViewId(viewIdResourceName: String?): Boolean {
        if (viewIdResourceName.isNullOrBlank()) return false
        val shortId = viewIdResourceName.substringAfter(":id/", viewIdResourceName).lowercase()
        return shortId in YOUTUBE_SKIP_VIEW_IDS
    }

    fun isKnownAdIndicatorViewId(viewIdResourceName: String?): Boolean {
        if (viewIdResourceName.isNullOrBlank()) return false
        val shortId = viewIdResourceName.substringAfter(":id/", viewIdResourceName).lowercase()
        return shortId in YOUTUBE_AD_INDICATOR_VIEW_IDS
    }

    fun evaluateYouTubeOverlay(
        viewIds: List<String>,
        texts: List<String>
    ): YouTubeAdSignal {
        val shortIds = viewIds
            .map { it.substringAfter(":id/", it).lowercase() }
            .toSet()

        val matchedSkipId = shortIds.firstOrNull { it in YOUTUBE_SKIP_VIEW_IDS }
        val matchedAdId = shortIds.firstOrNull { it in YOUTUBE_AD_INDICATOR_VIEW_IDS }

        val loweredTexts = texts.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val matchedSkipText = loweredTexts.firstOrNull { it in YOUTUBE_SKIP_TEXTS }
        val matchedAdMarker = loweredTexts.firstOrNull { text ->
            text == "ad" || YOUTUBE_AD_TEXT_MARKERS.any { marker -> text.contains(marker) }
        }

        val hasAdEvidence = matchedAdId != null || matchedAdMarker != null || matchedSkipId != null
        val isSkipAvailable = matchedSkipId != null || (hasAdEvidence && matchedSkipText != null)

        if (matchedSkipId != null) {
            return YouTubeAdSignal(
                isAdVisible = true,
                isSkipButtonAvailable = true,
                reason = "YouTube Skip button detected ($matchedSkipId)",
                matchedRule = "YouTube Skip Button"
            )
        }

        if (matchedAdId != null) {
            return YouTubeAdSignal(
                isAdVisible = true,
                isSkipButtonAvailable = matchedSkipText != null,
                reason = "YouTube ad player badge detected ($matchedAdId)",
                matchedRule = "YouTube Ad Overlay"
            )
        }

        if (matchedAdMarker != null) {
            return YouTubeAdSignal(
                isAdVisible = true,
                isSkipButtonAvailable = matchedSkipText != null,
                reason = "YouTube ad marker “$matchedAdMarker” visible",
                matchedRule = "YouTube Sponsored Label"
            )
        }

        return YouTubeAdSignal(
            isAdVisible = false,
            isSkipButtonAvailable = false,
            reason = "No YouTube ad overlay detected",
            matchedRule = null
        )
    }

    fun evaluate(
        track: TrackSnapshot,
        rules: List<DetectionRuleEntity>,
        strictShortClipDetection: Boolean
    ): AdDetectionResult {
        val title = track.title.trim()
        val artist = track.artist.trim()
        val album = track.album.trim()
        val subText = track.subText.trim()
        val extraText = track.extraText.trim()

        val titleLower = title.lowercase()
        val artistLower = artist.lowercase()
        val anyTextLower = listOf(title, artist, album, subText, extraText)
            .filter { it.isNotEmpty() }
            .joinToString(" | ")
            .lowercase()

        // 1. Check user-enabled custom and built-in rules first
        val enabledRules = rules.filter { it.isEnabled && it.pattern.isNotBlank() }
        for (rule in enabledRules) {
            val patternLower = rule.pattern.trim().lowercase()
            val matches = when (rule.matchField) {
                MatchField.TITLE -> titleLower.contains(patternLower)
                MatchField.ARTIST -> artistLower.contains(patternLower)
                MatchField.ANY -> anyTextLower.contains(patternLower)
            }
            if (matches) {
                return AdDetectionResult(
                    isAd = true,
                    confidence = if (rule.isBuiltIn) 0.96f else 0.99f,
                    reason = "Matched ${if (rule.isBuiltIn) "signature" else "custom rule"} “${rule.pattern}” in ${rule.matchField.label.lowercase()}",
                    matchedRule = rule.pattern
                )
            }
        }

        // 2. Structural heuristic: exact ad/brand placeholder title with missing artist & album
        if (titleLower in EXACT_BRAND_AD_TITLES && artist.isEmpty() && album.isEmpty()) {
            return AdDetectionResult(
                isAd = true,
                confidence = 0.94f,
                reason = "Generic title “$title” with empty artist and album metadata",
                matchedRule = "${track.sourceApp.shortLabel} Brand Placeholder"
            )
        }

        // 3. Structural heuristic: self-promo title/artist
        if ((titleLower == "spotify" && (artistLower == "spotify" || artistLower.isEmpty())) ||
            (titleLower == "youtube" && (artistLower == "youtube" || artistLower.isEmpty()))
        ) {
            return AdDetectionResult(
                isAd = true,
                confidence = 0.95f,
                reason = "${track.sourceApp.shortLabel} self-promo metadata signature detected",
                matchedRule = "${track.sourceApp.shortLabel} Self-Promo"
            )
        }

        // 4. Optional strict short-clip heuristic (<= 35s with empty artist or album)
        if (
            strictShortClipDetection &&
            track.durationMs in 1_000L..35_000L &&
            (artist.isEmpty() || album.isEmpty())
        ) {
            val secs = (track.durationMs / 1000L).coerceAtLeast(1L)
            return AdDetectionResult(
                isAd = true,
                confidence = 0.72f,
                reason = "Strict mode flagged ${secs}s clip with incomplete track info",
                matchedRule = "Short Clip (<=35s)"
            )
        }

        return AdDetectionResult(
            isAd = false,
            confidence = 0.05f,
            reason = if (artist.isNotEmpty()) {
                "Verified ${track.sourceApp.shortLabel} playback ($artist)"
            } else {
                "No ad signature matched"
            },
            matchedRule = null
        )
    }
}
