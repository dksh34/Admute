package com.example.data

enum class MediaSourceApp(val label: String, val shortLabel: String) {
    SPOTIFY(label = "Spotify", shortLabel = "Spotify"),
    YOUTUBE(label = "YouTube", shortLabel = "YouTube"),
    YOUTUBE_MUSIC(label = "YouTube Music", shortLabel = "YT Music")
}

enum class MuteMethod(val label: String, val subtitle: String) {
    STREAM_MUTE(
        label = "Stream Mute",
        subtitle = "Mutes media audio cleanly without moving your volume slider"
    ),
    ZERO_VOLUME(
        label = "Zero Volume",
        subtitle = "Saves exact level, drops to 0, and supports smooth fade-in"
    )
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class MatchField(val label: String) {
    ANY("Any Field"),
    TITLE("Title"),
    ARTIST("Artist")
}

data class UserPreferences(
    val isProtectionEnabled: Boolean = true,
    val spotifyEnabled: Boolean = true,
    val youtubeEnabled: Boolean = true,
    val youtubeMusicEnabled: Boolean = true,
    val youtubeAutoClickSkip: Boolean = true,
    val muteMethod: MuteMethod = MuteMethod.STREAM_MUTE,
    val autoSkipEnabled: Boolean = true,
    val skipRetryDelayMs: Long = 2500L,
    val unmuteDelayMs: Long = 600L,
    val fadeRestoreEnabled: Boolean = true,
    val strictShortClipDetection: Boolean = false,
    val safetyTimeoutSec: Int = 90,
    val showStatusNotification: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sponsorSkipEnabled: Boolean = true,
    val sponsorDefaultAction: SponsorAction = SponsorAction.SKIP,
    val enabledSponsorCategories: Set<SponsorCategory> = SponsorCategory.defaultEnabled(),
    val sponsorMinDurationSec: Int = 0
)

data class TrackSnapshot(
    val packageName: String,
    val title: String,
    val artist: String,
    val album: String,
    val subText: String = "",
    val extraText: String = "",
    val durationMs: Long = 0L,
    val isPlaying: Boolean = true,
    val source: String = "MediaSession",
    val sourceApp: MediaSourceApp = MediaSourceApp.SPOTIFY,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AdDetectionResult(
    val isAd: Boolean,
    val confidence: Float,
    val reason: String,
    val matchedRule: String? = null
)

data class YouTubeAdSignal(
    val isAdVisible: Boolean,
    val isSkipButtonAvailable: Boolean,
    val reason: String,
    val matchedRule: String? = null
)

sealed interface ProtectionState {
    data object NeedsPermission : ProtectionState
    data object Disarmed : ProtectionState
    data object WaitingForSpotify : ProtectionState
    data class MonitoringMusic(val track: TrackSnapshot) : ProtectionState
    data class AdMuted(
        val track: TrackSnapshot,
        val startedAtMs: Long,
        val reason: String,
        val matchedRule: String?,
        val skipAttempted: Boolean,
        val skipButtonClicked: Boolean = false,
        val skipCount: Int,
        val savedVolumePercent: Int,
        val sourceApp: MediaSourceApp = MediaSourceApp.SPOTIFY,
        val isManualOverride: Boolean = false
    ) : ProtectionState
}

data class EngineSnapshot(
    val state: ProtectionState = ProtectionState.WaitingForSpotify,
    val isListenerConnected: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasAccessibilityAccess: Boolean = false,
    val isAccessibilityConnected: Boolean = false,
    val isAudioCurrentlyMuted: Boolean = false,
    val currentVolumePercent: Int = 0,
    val lastTrack: TrackSnapshot? = null,
    val lastDetection: AdDetectionResult? = null,
    val lastSkipStatus: String? = null,
    val isTestingMute: Boolean = false,
    val sponsorSession: SponsorSessionState = SponsorSessionState()
)
