package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.muteBeatDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mutebeat_prefs"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
        val SPOTIFY_ENABLED = booleanPreferencesKey("spotify_enabled")
        val YOUTUBE_ENABLED = booleanPreferencesKey("youtube_enabled")
        val YOUTUBE_MUSIC_ENABLED = booleanPreferencesKey("youtube_music_enabled")
        val YOUTUBE_AUTO_CLICK_SKIP = booleanPreferencesKey("youtube_auto_click_skip")
        val MUTE_METHOD = stringPreferencesKey("mute_method")
        val AUTO_SKIP_ENABLED = booleanPreferencesKey("auto_skip_enabled")
        val SKIP_RETRY_DELAY_MS = longPreferencesKey("skip_retry_delay_ms")
        val UNMUTE_DELAY_MS = longPreferencesKey("unmute_delay_ms")
        val FADE_RESTORE_ENABLED = booleanPreferencesKey("fade_restore_enabled")
        val STRICT_SHORT_CLIP = booleanPreferencesKey("strict_short_clip")
        val SAFETY_TIMEOUT_SEC = intPreferencesKey("safety_timeout_sec")
        val SHOW_STATUS_NOTIFICATION = booleanPreferencesKey("show_status_notification")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SPONSOR_SKIP_ENABLED = booleanPreferencesKey("sponsor_skip_enabled")
        val SPONSOR_DEFAULT_ACTION = stringPreferencesKey("sponsor_default_action")
        val SPONSOR_CATEGORIES = stringSetPreferencesKey("sponsor_categories")
        val SPONSOR_MIN_DURATION_SEC = intPreferencesKey("sponsor_min_duration_sec")
    }

    val preferencesFlow: Flow<UserPreferences> = context.muteBeatDataStore.data.map { prefs ->
        val rawCategories = prefs[Keys.SPONSOR_CATEGORIES]
        val categories = rawCategories
            ?.mapNotNull { SponsorCategory.fromApiKey(it) }
            ?.toSet()
            ?: SponsorCategory.defaultEnabled()

        UserPreferences(
            isProtectionEnabled = prefs[Keys.PROTECTION_ENABLED] ?: true,
            spotifyEnabled = prefs[Keys.SPOTIFY_ENABLED] ?: true,
            youtubeEnabled = prefs[Keys.YOUTUBE_ENABLED] ?: true,
            youtubeMusicEnabled = prefs[Keys.YOUTUBE_MUSIC_ENABLED] ?: true,
            youtubeAutoClickSkip = prefs[Keys.YOUTUBE_AUTO_CLICK_SKIP] ?: true,
            muteMethod = prefs[Keys.MUTE_METHOD]
                ?.let { runCatching { MuteMethod.valueOf(it) }.getOrNull() }
                ?: MuteMethod.STREAM_MUTE,
            autoSkipEnabled = prefs[Keys.AUTO_SKIP_ENABLED] ?: true,
            skipRetryDelayMs = (prefs[Keys.SKIP_RETRY_DELAY_MS] ?: 2500L).coerceIn(1500L, 8000L),
            unmuteDelayMs = (prefs[Keys.UNMUTE_DELAY_MS] ?: 600L).coerceIn(0L, 2500L),
            fadeRestoreEnabled = prefs[Keys.FADE_RESTORE_ENABLED] ?: true,
            strictShortClipDetection = prefs[Keys.STRICT_SHORT_CLIP] ?: false,
            safetyTimeoutSec = (prefs[Keys.SAFETY_TIMEOUT_SEC] ?: 90).coerceIn(30, 180),
            showStatusNotification = prefs[Keys.SHOW_STATUS_NOTIFICATION] ?: true,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            sponsorSkipEnabled = prefs[Keys.SPONSOR_SKIP_ENABLED] ?: true,
            sponsorDefaultAction = prefs[Keys.SPONSOR_DEFAULT_ACTION]
                ?.let { runCatching { SponsorAction.valueOf(it) }.getOrNull() }
                ?: SponsorAction.SKIP,
            enabledSponsorCategories = categories,
            sponsorMinDurationSec = (prefs[Keys.SPONSOR_MIN_DURATION_SEC] ?: 0).coerceIn(0, 15)
        )
    }

    suspend fun setProtectionEnabled(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.PROTECTION_ENABLED] = enabled }
    }

    suspend fun setSpotifyEnabled(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.SPOTIFY_ENABLED] = enabled }
    }

    suspend fun setYouTubeEnabled(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.YOUTUBE_ENABLED] = enabled }
    }

    suspend fun setYouTubeMusicEnabled(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.YOUTUBE_MUSIC_ENABLED] = enabled }
    }

    suspend fun setYouTubeAutoClickSkip(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.YOUTUBE_AUTO_CLICK_SKIP] = enabled }
    }

    suspend fun setMuteMethod(method: MuteMethod) {
        context.muteBeatDataStore.edit { it[Keys.MUTE_METHOD] = method.name }
    }

    suspend fun setAutoSkipEnabled(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.AUTO_SKIP_ENABLED] = enabled }
    }

    suspend fun setSkipRetryDelayMs(delayMs: Long) {
        context.muteBeatDataStore.edit { it[Keys.SKIP_RETRY_DELAY_MS] = delayMs.coerceIn(1500L, 8000L) }
    }

    suspend fun setUnmuteDelayMs(delayMs: Long) {
        context.muteBeatDataStore.edit { it[Keys.UNMUTE_DELAY_MS] = delayMs.coerceIn(0L, 2500L) }
    }

    suspend fun setFadeRestoreEnabled(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.FADE_RESTORE_ENABLED] = enabled }
    }

    suspend fun setStrictShortClipDetection(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.STRICT_SHORT_CLIP] = enabled }
    }

    suspend fun setSafetyTimeoutSec(seconds: Int) {
        context.muteBeatDataStore.edit { it[Keys.SAFETY_TIMEOUT_SEC] = seconds.coerceIn(30, 180) }
    }

    suspend fun setShowStatusNotification(show: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.SHOW_STATUS_NOTIFICATION] = show }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.muteBeatDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSponsorSkipEnabled(enabled: Boolean) {
        context.muteBeatDataStore.edit { it[Keys.SPONSOR_SKIP_ENABLED] = enabled }
    }

    suspend fun setSponsorDefaultAction(action: SponsorAction) {
        context.muteBeatDataStore.edit { it[Keys.SPONSOR_DEFAULT_ACTION] = action.name }
    }

    suspend fun toggleSponsorCategory(category: SponsorCategory) {
        context.muteBeatDataStore.edit { prefs ->
            val current = prefs[Keys.SPONSOR_CATEGORIES]
                ?.toMutableSet()
                ?: SponsorCategory.defaultEnabled().map { it.apiKey }.toMutableSet()
            if (category.apiKey in current) {
                current.remove(category.apiKey)
            } else {
                current.add(category.apiKey)
            }
            prefs[Keys.SPONSOR_CATEGORIES] = current
        }
    }

    suspend fun setSponsorMinDurationSec(seconds: Int) {
        context.muteBeatDataStore.edit { it[Keys.SPONSOR_MIN_DURATION_SEC] = seconds.coerceIn(0, 15) }
    }
}
