package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.AdDetectionResult
import com.example.data.AdEventEntity
import com.example.data.DetectionRuleEntity
import com.example.data.EngineSnapshot
import com.example.data.MatchField
import com.example.data.MuteMethod
import com.example.data.SponsorAction
import com.example.data.SponsorCategory
import com.example.data.SponsorSegment
import com.example.data.ThemeMode
import com.example.data.TrackSnapshot
import com.example.data.UserPreferences
import com.example.engine.AdDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
    ALL("All"),
    SPOTIFY("Spotify"),
    YOUTUBE("YouTube"),
    SKIP_SENT("Skip Sent")
}

data class MuteBeatUiState(
    val engine: EngineSnapshot = EngineSnapshot(),
    val preferences: UserPreferences = UserPreferences(),
    val adEvents: List<AdEventEntity> = emptyList(),
    val rules: List<DetectionRuleEntity> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val historyQuery: String = "",
    val testerTitle: String = "",
    val testerArtist: String = "",
    val testerResult: AdDetectionResult? = null,
    val messageBanner: String? = null
)

class MuteBeatViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val localFilter = MutableStateFlow(HistoryFilter.ALL)
    private val localQuery = MutableStateFlow("")
    private val testerInputs = MutableStateFlow("" to "")
    private val messageBanner = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        container.coordinator.snapshot,
        container.preferencesRepository.preferencesFlow,
        container.repository.adEvents,
        container.repository.detectionRules
    ) { engine, prefs, events, rules ->
        BaseData(engine, prefs, events, rules)
    }

    val uiState: StateFlow<MuteBeatUiState> = combine(
        baseDataFlow,
        localFilter,
        localQuery,
        testerInputs,
        messageBanner
    ) { base, filter, query, tester, banner ->
        val sampleResult = if (tester.first.isNotBlank() || tester.second.isNotBlank()) {
            AdDetector.evaluate(
                track = TrackSnapshot(
                    packageName = "com.spotify.music",
                    title = tester.first,
                    artist = tester.second,
                    album = "",
                    durationMs = 20_000L,
                    source = "Rule Tester"
                ),
                rules = base.rules,
                strictShortClipDetection = base.preferences.strictShortClipDetection
            )
        } else {
            null
        }
        MuteBeatUiState(
            engine = base.engine,
            preferences = base.preferences,
            adEvents = base.events,
            rules = base.rules,
            historyFilter = filter,
            historyQuery = query,
            testerTitle = tester.first,
            testerArtist = tester.second,
            testerResult = sampleResult,
            messageBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MuteBeatUiState()
    )

    fun refreshPermissions() {
        container.coordinator.refreshPermissionStatus()
    }

    fun toggleProtection() {
        val current = uiState.value.preferences.isProtectionEnabled
        viewModelScope.launch {
            container.preferencesRepository.setProtectionEnabled(!current)
        }
    }

    fun toggleManualMute() {
        container.coordinator.toggleManualMute()
    }

    fun unmuteNow() {
        container.coordinator.forceUnmuteNow(logEvent = true)
    }

    fun runAudioMuteSelfTest() {
        container.coordinator.runAudioMuteSelfTest()
    }

    fun flagCurrentTrackAsRule(title: String) {
        val cleaned = title.trim()
        if (cleaned.length < 2) {
            messageBanner.value = "Track title is too short to create a rule."
            return
        }
        viewModelScope.launch {
            val saved = container.repository.addCustomRule(cleaned, MatchField.TITLE)
            messageBanner.value = if (saved) {
                "Added “$cleaned” to ad blocking rules."
            } else {
                "Could not save rule."
            }
        }
    }

    fun addCustomRule(pattern: String, field: MatchField) {
        viewModelScope.launch {
            val saved = container.repository.addCustomRule(pattern, field)
            messageBanner.value = if (saved) {
                "Rule “${pattern.trim()}” enabled."
            } else {
                "Enter at least 2 characters for the rule."
            }
        }
    }

    fun toggleRule(rule: DetectionRuleEntity) {
        viewModelScope.launch {
            container.repository.toggleRule(rule)
        }
    }

    fun deleteCustomRule(ruleId: Long) {
        viewModelScope.launch {
            container.repository.deleteCustomRule(ruleId)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            container.repository.deleteAdEvent(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            container.repository.clearAllHistory()
            messageBanner.value = "Ad history cleared."
        }
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        localFilter.value = filter
    }

    fun setHistoryQuery(query: String) {
        localQuery.value = query
    }

    fun updateTesterTitle(title: String) {
        testerInputs.value = title to testerInputs.value.second
    }

    fun updateTesterArtist(artist: String) {
        testerInputs.value = testerInputs.value.first to artist
    }

    fun clearBannerMessage() {
        messageBanner.value = null
    }

    fun showMessage(msg: String) {
        messageBanner.value = msg
    }

    fun setMuteMethod(method: MuteMethod) {
        viewModelScope.launch { container.preferencesRepository.setMuteMethod(method) }
    }

    fun setAutoSkipEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setAutoSkipEnabled(enabled) }
    }

    fun setSkipRetryDelayMs(delayMs: Long) {
        viewModelScope.launch { container.preferencesRepository.setSkipRetryDelayMs(delayMs) }
    }

    fun setUnmuteDelayMs(delayMs: Long) {
        viewModelScope.launch { container.preferencesRepository.setUnmuteDelayMs(delayMs) }
    }

    fun setFadeRestoreEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setFadeRestoreEnabled(enabled) }
    }

    fun setStrictShortClipDetection(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setStrictShortClipDetection(enabled) }
    }

    fun setSafetyTimeoutSec(seconds: Int) {
        viewModelScope.launch { container.preferencesRepository.setSafetyTimeoutSec(seconds) }
    }

    fun setShowStatusNotification(show: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setShowStatusNotification(show) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.preferencesRepository.setThemeMode(mode) }
    }

    fun setSpotifyEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setSpotifyEnabled(enabled) }
    }

    fun setYouTubeEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setYouTubeEnabled(enabled) }
    }

    fun setYouTubeMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setYouTubeMusicEnabled(enabled) }
    }

    fun setYouTubeAutoClickSkip(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setYouTubeAutoClickSkip(enabled) }
    }

    fun loadSponsorVideo(input: String): Boolean {
        val videoId = container.coordinator.loadSponsorVideo(input)
        return if (videoId != null) {
            messageBanner.value = "Loaded SponsorBlock check for $videoId"
            true
        } else {
            messageBanner.value = "Enter a valid YouTube link or 11-character Video ID."
            false
        }
    }

    fun clearSponsorSession() {
        container.coordinator.clearSponsorSession()
    }

    fun skipSponsorSegmentNow(segment: SponsorSegment) {
        container.coordinator.skipSponsorSegmentNow(segment)
    }

    fun setSponsorSkipEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setSponsorSkipEnabled(enabled) }
    }

    fun setSponsorDefaultAction(action: SponsorAction) {
        viewModelScope.launch { container.preferencesRepository.setSponsorDefaultAction(action) }
    }

    fun toggleSponsorCategory(category: SponsorCategory) {
        viewModelScope.launch { container.preferencesRepository.toggleSponsorCategory(category) }
    }

    fun setSponsorMinDurationSec(seconds: Int) {
        viewModelScope.launch { container.preferencesRepository.setSponsorMinDurationSec(seconds) }
    }

    private data class BaseData(
        val engine: EngineSnapshot,
        val preferences: UserPreferences,
        val events: List<AdEventEntity>,
        val rules: List<DetectionRuleEntity>
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MuteBeatViewModel(container) as T
        }
    }
}
