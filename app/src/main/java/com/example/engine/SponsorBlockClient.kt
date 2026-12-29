package com.example.engine

import com.example.data.SponsorCategory
import com.example.data.SponsorSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

class SponsorBlockClient {

    suspend fun fetchSegments(
        videoId: String,
        categories: Set<SponsorCategory> = SponsorCategory.entries.toSet()
    ): Result<List<SponsorSegment>> = withContext(Dispatchers.IO) {
        runCatching {
            val prefix = sha256Prefix(videoId, length = 4)
            val categoriesJson = JSONArray(categories.map { it.apiKey }).toString()
            val actionsJson = JSONArray(listOf("skip", "mute")).toString()
            val encodedCategories = URLEncoder.encode(categoriesJson, "UTF-8")
            val encodedActions = URLEncoder.encode(actionsJson, "UTF-8")

            val endpoint =
                "$BASE_URL/api/skipSegments/$prefix?categories=$encodedCategories&actionTypes=$encodedActions"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AdMute-Android/1.0")
            }

            try {
                val statusCode = connection.responseCode
                if (statusCode == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@runCatching emptyList()
                }
                if (statusCode !in 200..299) {
                    throw IllegalStateException("SponsorBlock HTTP $statusCode")
                }

                val body = BufferedReader(InputStreamReader(connection.inputStream)).use {
                    it.readText()
                }
                parseHashPrefixResponse(body, targetVideoId = videoId)
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        private const val BASE_URL = "https://sponsor.ajay.app"

        fun sha256Prefix(videoId: String, length: Int = 4): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(videoId.toByteArray(Charsets.UTF_8))
            val hex = buildString(digest.size * 2) {
                for (byte in digest) {
                    append(String.format("%02x", byte))
                }
            }
            return hex.take(length.coerceIn(4, 32))
        }

        fun parseHashPrefixResponse(
            jsonBody: String,
            targetVideoId: String
        ): List<SponsorSegment> {
            val root = JSONArray(jsonBody)
            for (i in 0 until root.length()) {
                val videoObj = root.optJSONObject(i) ?: continue
                if (videoObj.optString("videoID") != targetVideoId) continue

                val segmentsArray = videoObj.optJSONArray("segments") ?: return emptyList()
                val parsed = mutableListOf<SponsorSegment>()
                for (j in 0 until segmentsArray.length()) {
                    val segObj = segmentsArray.optJSONObject(j) ?: continue
                    val category = SponsorCategory.fromApiKey(segObj.optString("category")) ?: continue
                    val bounds = segObj.optJSONArray("segment") ?: continue
                    if (bounds.length() < 2) continue

                    val startMs = (bounds.optDouble(0, 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                    val endMs = (bounds.optDouble(1, 0.0) * 1000.0).toLong().coerceAtLeast(startMs)
                    val videoDurMs = (segObj.optDouble("videoDuration", 0.0) * 1000.0).toLong().coerceAtLeast(0L)

                    if (endMs <= startMs) continue

                    parsed.add(
                        SponsorSegment(
                            uuid = segObj.optString("UUID", "$targetVideoId-$j-$startMs"),
                            category = category,
                            apiActionType = segObj.optString("actionType", "skip"),
                            startMs = startMs,
                            endMs = endMs,
                            videoDurationMs = videoDurMs
                        )
                    )
                }
                return parsed.sortedBy { it.startMs }
            }
            return emptyList()
        }
    }
}
