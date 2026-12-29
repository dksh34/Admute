package com.example.data

enum class SponsorCategory(
    val apiKey: String,
    val label: String,
    val description: String,
    val colorHex: Long
) {
    SPONSOR(
        apiKey = "sponsor",
        label = "Sponsor",
        description = "Paid promotions, ad reads, and sponsor spots",
        colorHex = 0xFF1CE882
    ),
    SELF_PROMO(
        apiKey = "selfpromo",
        label = "Self-Promo",
        description = "Unpaid merch, Patreon, or channel plugs",
        colorHex = 0xFFFFD166
    ),
    INTERACTION(
        apiKey = "interaction",
        label = "Interaction",
        description = "Like, subscribe, and comment reminders",
        colorHex = 0xFFC084FC
    ),
    INTRO(
        apiKey = "intro",
        label = "Intro",
        description = "Opening animations and silent pauses",
        colorHex = 0xFF38BDF8
    ),
    OUTRO(
        apiKey = "outro",
        label = "Outro",
        description = "Endcards and credits sequences",
        colorHex = 0xFF60A5FA
    ),
    PREVIEW(
        apiKey = "preview",
        label = "Preview",
        description = "Recaps and quick previews of upcoming clips",
        colorHex = 0xFF2DD4BF
    ),
    FILLER(
        apiKey = "filler",
        label = "Filler",
        description = "Tangential jokes or off-topic segments",
        colorHex = 0xFFFB7185
    ),
    MUSIC_OFFTOPIC(
        apiKey = "music_offtopic",
        label = "Non-Music",
        description = "Skits or intros inside music videos",
        colorHex = 0xFFFF9F43
    );

    companion object {
        fun fromApiKey(key: String): SponsorCategory? =
            entries.firstOrNull { it.apiKey.equals(key, ignoreCase = true) }

        fun defaultEnabled(): Set<SponsorCategory> = setOf(
            SPONSOR,
            SELF_PROMO,
            INTERACTION,
            INTRO,
            OUTRO,
            MUSIC_OFFTOPIC
        )
    }
}

enum class SponsorAction(val label: String) {
    SKIP("Auto-Skip"),
    MUTE("Auto-Mute")
}

data class SponsorSegment(
    val uuid: String,
    val category: SponsorCategory,
    val apiActionType: String,
    val startMs: Long,
    val endMs: Long,
    val videoDurationMs: Long
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

sealed interface SponsorLoadStatus {
    data object Idle : SponsorLoadStatus
    data class Loading(val videoId: String) : SponsorLoadStatus
    data class Loaded(val videoId: String, val segmentCount: Int) : SponsorLoadStatus
    data class Empty(val videoId: String) : SponsorLoadStatus
    data class Error(val videoId: String, val message: String) : SponsorLoadStatus
}

data class SponsorSessionState(
    val status: SponsorLoadStatus = SponsorLoadStatus.Idle,
    val activeVideoId: String? = null,
    val segments: List<SponsorSegment> = emptyList(),
    val videoDurationMs: Long = 0L,
    val currentPositionMs: Long = 0L,
    val activeSegmentUuid: String? = null,
    val skippedCountInVideo: Int = 0
)
