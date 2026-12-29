package com.example.engine

object YouTubeUrlParser {

    private val RAW_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val URL_PATTERNS = listOf(
        Regex("""(?:youtube\.com|music\.youtube\.com|m\.youtube\.com)/watch\?(?:[^#\s]*&)?v=([A-Za-z0-9_-]{11})"""),
        Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com|m\.youtube\.com)/shorts/([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com|m\.youtube\.com)/embed/([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com|m\.youtube\.com)/live/([A-Za-z0-9_-]{11})""")
    )

    fun extractVideoId(input: String?): String? {
        val trimmed = input?.trim() ?: return null
        if (trimmed.isEmpty()) return null

        if (RAW_ID_REGEX.matches(trimmed)) {
            return trimmed
        }

        for (pattern in URL_PATTERNS) {
            val match = pattern.find(trimmed)
            if (match != null) {
                return match.groupValues[1]
            }
        }
        return null
    }
}
