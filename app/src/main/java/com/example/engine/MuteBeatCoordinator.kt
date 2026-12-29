package com.example.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AdDetectionResult
import com.example.data.AdEventEntity
import com.example.data.DetectionRuleEntity
import com.example.data.EngineSnapshot
import com.example.data.MediaSourceApp
import com.example.data.MuteBeatRepository
import com.example.data.PreferencesRepository
import com.example.data.ProtectionState
import com.example.data.SponsorAction
import com.example.data.SponsorLoadStatus
import com.example.data.SponsorSegment
import com.example.data.SponsorSessionState
import com.example.data.TrackSnapshot
import com.example.data.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MuteBeatCoordinator(
    private val context: Context,
    private val repository: MuteBeatRepository,
    private val preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioController = AudioMuteController(context)
    private val sponsorClient = SponsorBlockClient()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    private val _snapshot = MutableStateFlow(EngineSnapshot())
    val snapshot: StateFlow<EngineSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var currentPrefs = UserPreferences()

    @Volatile
    private var currentRules: List<DetectionRuleEntity> = emptyList()

    @Volatile
    private var activeMediaController: MediaController? = null

    private var unmuteJob: Job? = null
    private var safetyTimeoutJob: Job? = null
    private var skipRetryJob: Job? = null
    private var testMuteJob: Job? = null
    private var sponsorPollJob: Job? = null
    private var sponsorMutedSegmentUuid: String? = null
    private val recentlySkippedSegmentUuids = mutableSetOf<String>()

    init {
        ensureNotificationChannel()
        refreshPermissionStatus()

        scope.launch {
            repository.seedBuiltInRulesIfEmpty()
        }
        scope.launch {
            preferencesRepository.preferencesFlow.collectLatest { prefs ->
                val wasEnabled = currentPrefs.isProtectionEnabled
                currentPrefs = prefs
                if (wasEnabled && !prefs.isProtectionEnabled) {
                    onProtectionDisarmed()
                } else if (!wasEnabled && prefs.isProtectionEnabled) {
                    refreshPermissionStatus()
                    _snapshot.value.lastTrack?.let { handleTrackSnapshot(it) }
                }
            }
        }
        scope.launch {
            repository.detectionRules.collectLatest { rules ->
                currentRules = rules
            }
        }
    }

    fun shouldAutoClickYouTubeSkip(): Boolean =
        currentPrefs.isProtectionEnabled && currentPrefs.youtubeAutoClickSkip

    fun setActiveMediaController(controller: MediaController?) {
        activeMediaController = controller
        if (controller != null && _snapshot.value.sponsorSession.segments.isNotEmpty()) {
            startSponsorPositionTicker()
        }
    }

    fun loadSponsorVideo(input: String): String? {
        val videoId = YouTubeUrlParser.extractVideoId(input) ?: return null
        recentlySkippedSegmentUuids.clear()
        sponsorMutedSegmentUuid = null

        _snapshot.update {
            it.copy(
                sponsorSession = SponsorSessionState(
                    status = SponsorLoadStatus.Loading(videoId),
                    activeVideoId = videoId,
                    segments = emptyList(),
                    videoDurationMs = it.lastTrack?.takeIf { t ->
                        t.sourceApp == MediaSourceApp.YOUTUBE || t.sourceApp == MediaSourceApp.YOUTUBE_MUSIC
                    }?.durationMs ?: 0L,
                    currentPositionMs = 0L,
                    activeSegmentUuid = null,
                    skippedCountInVideo = 0
                )
            )
        }

        scope.launch {
            val result = sponsorClient.fetchSegments(videoId = videoId)
            result.onSuccess { segments ->
                val inferredDuration = segments.maxOfOrNull { it.videoDurationMs }?.takeIf { it > 0L }
                    ?: segments.maxOfOrNull { it.endMs } ?: 0L

                _snapshot.update { current ->
                    val existingDuration = current.sponsorSession.videoDurationMs
                    val finalDuration = if (existingDuration > 0L) existingDuration else inferredDuration
                    current.copy(
                        sponsorSession = current.sponsorSession.copy(
                            status = if (segments.isEmpty()) {
                                SponsorLoadStatus.Empty(videoId)
                            } else {
                                SponsorLoadStatus.Loaded(videoId, segments.size)
                            },
                            segments = segments,
                            videoDurationMs = finalDuration
                        )
                    )
                }

                if (segments.isNotEmpty()) {
                    startSponsorPositionTicker()
                }
            }.onFailure { err ->
                _snapshot.update { current ->
                    current.copy(
                        sponsorSession = current.sponsorSession.copy(
                            status = SponsorLoadStatus.Error(
                                videoId,
                                err.message ?: "Unable to reach SponsorBlock"
                            ),
                            segments = emptyList()
                        )
                    )
                }
            }
        }
        return videoId
    }

    fun clearSponsorSession() {
        sponsorPollJob?.cancel()
        recentlySkippedSegmentUuids.clear()
        if (sponsorMutedSegmentUuid != null) {
            sponsorMutedSegmentUuid = null
            scope.launch { audioController.unmute(currentPrefs.fadeRestoreEnabled) }
        }
        _snapshot.update { it.copy(sponsorSession = SponsorSessionState()) }
    }

    fun skipSponsorSegmentNow(segment: SponsorSegment) {
        val controller = activeMediaController
        val sought = audioController.seekTo(controller, segment.endMs)
        recentlySkippedSegmentUuids.add(segment.uuid)

        _snapshot.update { current ->
            current.copy(
                sponsorSession = current.sponsorSession.copy(
                    currentPositionMs = if (sought) segment.endMs else current.sponsorSession.currentPositionMs,
                    activeSegmentUuid = null,
                    skippedCountInVideo = current.sponsorSession.skippedCountInVideo + 1
                ),
                lastSkipStatus = if (sought) {
                    "Skipped ${segment.category.label}"
                } else {
                    "Jump ready • start YouTube playback to seek"
                }
            )
        }

        if (sought) {
            scope.launch {
                repository.logAdEvent(
                    AdEventEntity(
                        title = "SponsorBlock: ${segment.category.label}",
                        artist = _snapshot.value.sponsorSession.activeVideoId ?: "YouTube Video",
                        sourceApp = MediaSourceApp.YOUTUBE.label,
                        reason = "Skipped ${segment.category.description.lowercase()}",
                        matchedRule = "SponsorBlock (${segment.category.apiKey})",
                        actionTaken = "SPONSOR_SKIPPED",
                        skipAttempted = true,
                        skipSucceeded = true,
                        durationMutedMs = segment.durationMs,
                        timestampMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun startSponsorPositionTicker() {
        sponsorPollJob?.cancel()
        sponsorPollJob = scope.launch {
            while (true) {
                delay(350L)
                val session = _snapshot.value.sponsorSession
                if (session.segments.isEmpty()) break

                val controller = activeMediaController
                val playbackState = controller?.playbackState
                val isYouTubePlaying = playbackState != null &&
                    playbackState.state == PlaybackState.STATE_PLAYING &&
                    (AdDetector.isYouTubePackage(controller.packageName))

                if (!isYouTubePlaying) continue

                val elapsed = (SystemClock.elapsedRealtime() - playbackState.lastPositionUpdateTime)
                    .coerceAtLeast(0L)
                val speed = if (playbackState.playbackSpeed > 0f) playbackState.playbackSpeed else 1f
                val livePositionMs = (playbackState.position + (elapsed * speed).toLong()).coerceAtLeast(0L)

                val minDurMs = currentPrefs.sponsorMinDurationSec * 1000L
                val activeSegment = if (currentPrefs.isProtectionEnabled && currentPrefs.sponsorSkipEnabled) {
                    SponsorSegmentMatcher.findActiveSegment(
                        segments = session.segments,
                        positionMs = livePositionMs,
                        enabledCategories = currentPrefs.enabledSponsorCategories,
                        minDurationMs = minDurMs,
                        recentlySkippedUuids = recentlySkippedSegmentUuids
                    )
                } else {
                    null
                }

                // Release sponsor-segment mute once playback passes segment end
                val mutedUuid = sponsorMutedSegmentUuid
                if (mutedUuid != null && activeSegment?.uuid != mutedUuid) {
                    sponsorMutedSegmentUuid = null
                    audioController.unmute(currentPrefs.fadeRestoreEnabled)
                }

                _snapshot.update { current ->
                    current.copy(
                        sponsorSession = current.sponsorSession.copy(
                            currentPositionMs = livePositionMs,
                            activeSegmentUuid = activeSegment?.uuid
                        )
                    )
                }

                if (activeSegment != null) {
                    val shouldMuteOnly = currentPrefs.sponsorDefaultAction == SponsorAction.MUTE ||
                        activeSegment.apiActionType.equals("mute", ignoreCase = true)

                    if (shouldMuteOnly) {
                        if (sponsorMutedSegmentUuid != activeSegment.uuid) {
                            sponsorMutedSegmentUuid = activeSegment.uuid
                            audioController.mute(currentPrefs.muteMethod)
                            _snapshot.update {
                                it.copy(
                                    isAudioCurrentlyMuted = true,
                                    lastSkipStatus = "Muting ${activeSegment.category.label} segment"
                                )
                            }
                            repository.logAdEvent(
                                AdEventEntity(
                                    title = "SponsorBlock: ${activeSegment.category.label}",
                                    artist = session.activeVideoId ?: "YouTube Video",
                                    sourceApp = MediaSourceApp.YOUTUBE.label,
                                    reason = "Muted ${activeSegment.category.label.lowercase()} segment",
                                    matchedRule = "SponsorBlock (${activeSegment.category.apiKey})",
                                    actionTaken = "SPONSOR_MUTED",
                                    skipAttempted = false,
                                    skipSucceeded = false,
                                    durationMutedMs = activeSegment.durationMs,
                                    timestampMs = System.currentTimeMillis()
                                )
                            )
                        }
                    } else {
                        // Brief mute while seeking to prevent audio blip
                        val wasAlreadyMuted = audioController.isMutedByEngine
                        if (!wasAlreadyMuted) audioController.mute(currentPrefs.muteMethod)
                        val sought = audioController.seekTo(controller, activeSegment.endMs)
                        if (sought) {
                            recentlySkippedSegmentUuids.add(activeSegment.uuid)
                            _snapshot.update { current ->
                                current.copy(
                                    sponsorSession = current.sponsorSession.copy(
                                        currentPositionMs = activeSegment.endMs,
                                        activeSegmentUuid = null,
                                        skippedCountInVideo = current.sponsorSession.skippedCountInVideo + 1
                                    ),
                                    lastSkipStatus = "SponsorBlock skipped ${activeSegment.category.label}"
                                )
                            }
                            repository.logAdEvent(
                                AdEventEntity(
                                    title = "SponsorBlock: ${activeSegment.category.label}",
                                    artist = session.activeVideoId ?: "YouTube Video",
                                    sourceApp = MediaSourceApp.YOUTUBE.label,
                                    reason = "Auto-skipped ${activeSegment.category.label.lowercase()} segment",
                                    matchedRule = "SponsorBlock (${activeSegment.category.apiKey})",
                                    actionTaken = "SPONSOR_SKIPPED",
                                    skipAttempted = true,
                                    skipSucceeded = true,
                                    durationMutedMs = activeSegment.durationMs,
                                    timestampMs = System.currentTimeMillis()
                                )
                            )
                        }
                        if (!wasAlreadyMuted) {
                            delay(240L)
                            audioController.unmute(currentPrefs.fadeRestoreEnabled)
                        }
                    }
                }
            }
        }
    }

    fun onListenerConnectionChanged(connected: Boolean) {
        _snapshot.update { it.copy(isListenerConnected = connected) }
        refreshPermissionStatus()
        if (!connected && audioController.isMutedByEngine) {
            val hasAnyAccess = PermissionHelper.hasNotificationListenerAccess(context) ||
                PermissionHelper.hasAccessibilityServiceAccess(context)
            if (!hasAnyAccess) {
                forceUnmuteNow(logEvent = true)
            }
        }
    }

    fun onAccessibilityConnectionChanged(connected: Boolean) {
        _snapshot.update { it.copy(isAccessibilityConnected = connected) }
        refreshPermissionStatus()
    }

    fun refreshPermissionStatus() {
        val hasNotif = PermissionHelper.hasNotificationListenerAccess(context)
        val hasAccess = PermissionHelper.hasAccessibilityServiceAccess(context)
        val hasAnyCoreAccess = hasNotif || hasAccess
        val volPercent = audioController.getCurrentVolumePercent()
        val isMuted = audioController.isStreamCurrentlyMuted()
        _snapshot.update { current ->
            val nextState = when {
                !currentPrefs.isProtectionEnabled -> {
                    if (current.state is ProtectionState.AdMuted && current.state.isManualOverride) {
                        current.state
                    } else {
                        ProtectionState.Disarmed
                    }
                }
                !hasAnyCoreAccess -> ProtectionState.NeedsPermission
                current.state is ProtectionState.NeedsPermission || current.state is ProtectionState.Disarmed -> {
                    ProtectionState.WaitingForSpotify
                }
                else -> current.state
            }
            current.copy(
                hasNotificationAccess = hasNotif,
                hasAccessibilityAccess = hasAccess,
                currentVolumePercent = volPercent,
                isAudioCurrentlyMuted = isMuted,
                state = nextState
            )
        }
    }

    fun onSourceAppRemoved(sourceApp: MediaSourceApp?) {
        val currentState = _snapshot.value.state
        if (audioController.isMutedByEngine && currentState is ProtectionState.AdMuted) {
            if (sourceApp == null || currentState.sourceApp == sourceApp) {
                scope.launch {
                    finishAdMuteSession(currentState, skipSucceeded = currentState.skipButtonClicked)
                }
            }
        }
        if (currentPrefs.isProtectionEnabled &&
            (PermissionHelper.hasNotificationListenerAccess(context) ||
                PermissionHelper.hasAccessibilityServiceAccess(context))
        ) {
            val currentTrackApp = _snapshot.value.lastTrack?.sourceApp
            if (sourceApp == null || currentTrackApp == sourceApp) {
                _snapshot.update {
                    it.copy(
                        state = ProtectionState.WaitingForSpotify,
                        lastSkipStatus = null
                    )
                }
            }
        }
    }

    fun onYouTubeOverlaySignal(
        isAdVisible: Boolean,
        sourceApp: MediaSourceApp,
        reason: String,
        matchedRule: String?,
        skipClicked: Boolean
    ) {
        if (!currentPrefs.isProtectionEnabled) return
        if (!isSourceAppEnabled(sourceApp)) return

        if (isAdVisible) {
            unmuteJob?.cancel()
            val currentState = _snapshot.value.state
            val adTrack = (_snapshot.value.lastTrack?.takeIf { it.sourceApp == sourceApp })
                ?: TrackSnapshot(
                    packageName = if (sourceApp == MediaSourceApp.YOUTUBE_MUSIC) {
                        AdDetector.YOUTUBE_MUSIC_PACKAGE
                    } else {
                        AdDetector.YOUTUBE_PACKAGE
                    },
                    title = "${sourceApp.shortLabel} Ad Overlay",
                    artist = sourceApp.label,
                    album = "",
                    isPlaying = true,
                    source = "Accessibility",
                    sourceApp = sourceApp
                )

            _snapshot.update {
                it.copy(
                    lastDetection = AdDetectionResult(
                        isAd = true,
                        confidence = 0.99f,
                        reason = reason,
                        matchedRule = matchedRule
                    )
                )
            }

            if (currentState is ProtectionState.AdMuted && !currentState.isManualOverride) {
                _snapshot.update {
                    it.copy(
                        state = currentState.copy(
                            reason = reason,
                            matchedRule = matchedRule ?: currentState.matchedRule,
                            skipButtonClicked = currentState.skipButtonClicked || skipClicked,
                            skipAttempted = currentState.skipAttempted || skipClicked,
                            skipCount = if (skipClicked) currentState.skipCount + 1 else currentState.skipCount,
                            sourceApp = sourceApp
                        ),
                        lastSkipStatus = if (skipClicked) "Tapped ${sourceApp.shortLabel} Skip button" else it.lastSkipStatus
                    )
                }
                if (skipClicked) {
                    showMutedNotification(skipTriggered = true, sourceApp = sourceApp)
                }
                return
            }

            val savedPercent = audioController.mute(currentPrefs.muteMethod)
            val adState = ProtectionState.AdMuted(
                track = adTrack,
                startedAtMs = System.currentTimeMillis(),
                reason = reason,
                matchedRule = matchedRule,
                skipAttempted = skipClicked,
                skipButtonClicked = skipClicked,
                skipCount = if (skipClicked) 1 else 0,
                savedVolumePercent = savedPercent,
                sourceApp = sourceApp,
                isManualOverride = false
            )

            _snapshot.update {
                it.copy(
                    state = adState,
                    isAudioCurrentlyMuted = true,
                    lastSkipStatus = if (skipClicked) "Tapped ${sourceApp.shortLabel} Skip button" else "Waiting for Skip button…"
                )
            }

            showMutedNotification(skipTriggered = skipClicked, sourceApp = sourceApp)
            scheduleSafetyTimeout()
        } else {
            val currentState = _snapshot.value.state
            if (currentState is ProtectionState.AdMuted &&
                !currentState.isManualOverride &&
                currentState.sourceApp == sourceApp &&
                unmuteJob?.isActive != true
            ) {
                unmuteJob = scope.launch {
                    val bufferMs = currentPrefs.unmuteDelayMs.coerceIn(0L, 1200L)
                    if (bufferMs > 0L) delay(bufferMs)
                    finishAdMuteSession(
                        adState = currentState,
                        skipSucceeded = currentState.skipButtonClicked,
                        nextMusicTrack = _snapshot.value.lastTrack?.takeIf { it.sourceApp == sourceApp }
                    )
                }
            }
        }
    }

    fun handleTrackSnapshot(track: TrackSnapshot) {
        if (!AdDetector.isSupportedPackage(track.packageName)) return
        val sourceApp = AdDetector.detectSourceApp(track.packageName) ?: return

        val detection = AdDetector.evaluate(
            track = track,
            rules = currentRules,
            strictShortClipDetection = currentPrefs.strictShortClipDetection
        )

        _snapshot.update {
            it.copy(
                lastTrack = track.copy(sourceApp = sourceApp),
                lastDetection = detection,
                currentVolumePercent = audioController.getCurrentVolumePercent(),
                isAudioCurrentlyMuted = audioController.isStreamCurrentlyMuted()
            )
        }

        if (!currentPrefs.isProtectionEnabled) return
        if (!isSourceAppEnabled(sourceApp)) return

        if (!PermissionHelper.hasNotificationListenerAccess(context) &&
            !PermissionHelper.hasAccessibilityServiceAccess(context)
        ) {
            _snapshot.update { it.copy(state = ProtectionState.NeedsPermission) }
            return
        }

        if (detection.isAd) {
            unmuteJob?.cancel()
            val currentState = _snapshot.value.state
            if (currentState is ProtectionState.AdMuted && !currentState.isManualOverride) {
                _snapshot.update {
                    it.copy(
                        state = currentState.copy(
                            track = track.copy(sourceApp = sourceApp),
                            reason = detection.reason,
                            matchedRule = detection.matchedRule,
                            sourceApp = sourceApp
                        )
                    )
                }
                return
            }

            val savedPercent = audioController.mute(currentPrefs.muteMethod)
            var skipAttempted = false
            var skipCount = 0
            var skipStatus: String? = null

            if (currentPrefs.autoSkipEnabled && track.isPlaying) {
                skipStatus = audioController.attemptSkip(activeMediaController)
                skipAttempted = true
                skipCount = 1
                scheduleSkipRetry(track)
            }

            val adState = ProtectionState.AdMuted(
                track = track.copy(sourceApp = sourceApp),
                startedAtMs = System.currentTimeMillis(),
                reason = detection.reason,
                matchedRule = detection.matchedRule,
                skipAttempted = skipAttempted,
                skipButtonClicked = false,
                skipCount = skipCount,
                savedVolumePercent = savedPercent,
                sourceApp = sourceApp,
                isManualOverride = false
            )

            _snapshot.update {
                it.copy(
                    state = adState,
                    isAudioCurrentlyMuted = true,
                    lastSkipStatus = skipStatus
                )
            }

            showMutedNotification(skipTriggered = skipAttempted, sourceApp = sourceApp)
            scheduleSafetyTimeout()
        } else {
            val currentState = _snapshot.value.state
            if (currentState is ProtectionState.AdMuted) {
                if (currentState.isManualOverride) return
                // For YouTube overlay ads, let Accessibility control unmuting so background title metadata doesn't prematurely unmute
                if (currentState.sourceApp == MediaSourceApp.YOUTUBE &&
                    currentState.track.source == "Accessibility"
                ) {
                    return
                }
                if (unmuteJob?.isActive != true) {
                    val elapsedSinceAdStart = System.currentTimeMillis() - currentState.startedAtMs
                    val likelySkipSucceeded = currentState.skipButtonClicked ||
                        (currentState.skipAttempted && elapsedSinceAdStart in 200L..6_000L)
                    unmuteJob = scope.launch {
                        val bufferMs = currentPrefs.unmuteDelayMs.coerceIn(0L, 2500L)
                        if (bufferMs > 0L) delay(bufferMs)
                        finishAdMuteSession(
                            adState = currentState,
                            skipSucceeded = likelySkipSucceeded,
                            nextMusicTrack = track.copy(sourceApp = sourceApp)
                        )
                    }
                }
            } else {
                _snapshot.update {
                    it.copy(
                        state = ProtectionState.MonitoringMusic(track.copy(sourceApp = sourceApp)),
                        isAudioCurrentlyMuted = audioController.isStreamCurrentlyMuted(),
                        currentVolumePercent = audioController.getCurrentVolumePercent()
                    )
                }
            }
        }
    }

    fun toggleManualMute() {
        val current = _snapshot.value.state
        if (current is ProtectionState.AdMuted) {
            forceUnmuteNow(logEvent = !current.isManualOverride)
            return
        }

        val lastTrack = _snapshot.value.lastTrack
        val sourceApp = lastTrack?.sourceApp ?: MediaSourceApp.SPOTIFY
        val track = lastTrack ?: TrackSnapshot(
            packageName = "com.spotify.music",
            title = "Manual Mute",
            artist = "",
            album = "",
            source = "Manual",
            sourceApp = sourceApp
        )
        val savedPercent = audioController.mute(currentPrefs.muteMethod)
        _snapshot.update {
            it.copy(
                state = ProtectionState.AdMuted(
                    track = track,
                    startedAtMs = System.currentTimeMillis(),
                    reason = "Muted manually by user",
                    matchedRule = "Manual Override",
                    skipAttempted = false,
                    skipButtonClicked = false,
                    skipCount = 0,
                    savedVolumePercent = savedPercent,
                    sourceApp = sourceApp,
                    isManualOverride = true
                ),
                isAudioCurrentlyMuted = true
            )
        }
        showMutedNotification(skipTriggered = false, sourceApp = sourceApp)
        scheduleSafetyTimeout()
    }

    fun forceUnmuteNow(logEvent: Boolean = true) {
        unmuteJob?.cancel()
        safetyTimeoutJob?.cancel()
        skipRetryJob?.cancel()

        val currentState = _snapshot.value.state
        if (currentState is ProtectionState.AdMuted && logEvent && !currentState.isManualOverride) {
            scope.launch {
                finishAdMuteSession(currentState, skipSucceeded = currentState.skipButtonClicked)
            }
        } else {
            scope.launch {
                audioController.unmute(currentPrefs.fadeRestoreEnabled)
                dismissStatusNotification()
                _snapshot.update {
                    val last = it.lastTrack
                    val hasAny = PermissionHelper.hasNotificationListenerAccess(context) ||
                        PermissionHelper.hasAccessibilityServiceAccess(context)
                    val nextState = when {
                        !currentPrefs.isProtectionEnabled -> ProtectionState.Disarmed
                        !hasAny -> ProtectionState.NeedsPermission
                        last != null -> ProtectionState.MonitoringMusic(last)
                        else -> ProtectionState.WaitingForSpotify
                    }
                    it.copy(
                        state = nextState,
                        isAudioCurrentlyMuted = audioController.isStreamCurrentlyMuted(),
                        currentVolumePercent = audioController.getCurrentVolumePercent(),
                        lastSkipStatus = null
                    )
                }
            }
        }
    }

    fun runAudioMuteSelfTest() {
        if (testMuteJob?.isActive == true) return
        if (audioController.isMutedByEngine) return

        testMuteJob = scope.launch {
            _snapshot.update { it.copy(isTestingMute = true) }
            audioController.mute(currentPrefs.muteMethod)
            _snapshot.update {
                it.copy(
                    isAudioCurrentlyMuted = true,
                    currentVolumePercent = audioController.getCurrentVolumePercent()
                )
            }
            delay(2000L)
            audioController.unmute(currentPrefs.fadeRestoreEnabled)
            _snapshot.update {
                it.copy(
                    isTestingMute = false,
                    isAudioCurrentlyMuted = audioController.isStreamCurrentlyMuted(),
                    currentVolumePercent = audioController.getCurrentVolumePercent()
                )
            }
        }
    }

    private fun isSourceAppEnabled(app: MediaSourceApp): Boolean = when (app) {
        MediaSourceApp.SPOTIFY -> currentPrefs.spotifyEnabled
        MediaSourceApp.YOUTUBE -> currentPrefs.youtubeEnabled
        MediaSourceApp.YOUTUBE_MUSIC -> currentPrefs.youtubeMusicEnabled
    }

    private fun onProtectionDisarmed() {
        unmuteJob?.cancel()
        safetyTimeoutJob?.cancel()
        skipRetryJob?.cancel()
        if (audioController.isMutedByEngine) {
            scope.launch {
                audioController.unmute(currentPrefs.fadeRestoreEnabled)
                dismissStatusNotification()
            }
        }
        _snapshot.update {
            it.copy(
                state = ProtectionState.Disarmed,
                isAudioCurrentlyMuted = audioController.isStreamCurrentlyMuted(),
                currentVolumePercent = audioController.getCurrentVolumePercent(),
                lastSkipStatus = null
            )
        }
    }

    private fun scheduleSkipRetry(adTrack: TrackSnapshot) {
        skipRetryJob?.cancel()
        val retryDelay = currentPrefs.skipRetryDelayMs.coerceIn(1500L, 8000L)
        skipRetryJob = scope.launch {
            delay(retryDelay)
            val state = _snapshot.value.state
            if (state is ProtectionState.AdMuted &&
                !state.isManualOverride &&
                !state.skipButtonClicked &&
                currentPrefs.autoSkipEnabled &&
                state.skipCount < 2 &&
                state.track.title == adTrack.title
            ) {
                val status = audioController.attemptSkip(activeMediaController)
                _snapshot.update {
                    it.copy(
                        state = state.copy(skipCount = state.skipCount + 1),
                        lastSkipStatus = "$status (retry)"
                    )
                }
            }
        }
    }

    private fun scheduleSafetyTimeout() {
        safetyTimeoutJob?.cancel()
        val timeoutMs = currentPrefs.safetyTimeoutSec.coerceIn(30, 180) * 1000L
        safetyTimeoutJob = scope.launch {
            delay(timeoutMs)
            val current = _snapshot.value.state
            if (current is ProtectionState.AdMuted) {
                finishAdMuteSession(current, skipSucceeded = current.skipButtonClicked)
            }
        }
    }

    private suspend fun finishAdMuteSession(
        adState: ProtectionState.AdMuted,
        skipSucceeded: Boolean,
        nextMusicTrack: TrackSnapshot? = null
    ) {
        safetyTimeoutJob?.cancel()
        skipRetryJob?.cancel()
        unmuteJob?.cancel()

        val durationMs = (System.currentTimeMillis() - adState.startedAtMs).coerceAtLeast(1_000L)
        audioController.unmute(currentPrefs.fadeRestoreEnabled)
        dismissStatusNotification()

        if (!adState.isManualOverride) {
            val actionTaken = when {
                adState.skipButtonClicked -> "SKIP_BUTTON_CLICKED"
                adState.skipAttempted -> "MUTED_AND_SKIP_SENT"
                else -> "MUTED"
            }
            repository.logAdEvent(
                AdEventEntity(
                    title = adState.track.title.ifBlank { "${adState.sourceApp.shortLabel} Ad" },
                    artist = adState.track.artist.ifBlank { adState.sourceApp.label },
                    sourceApp = adState.sourceApp.label,
                    reason = adState.reason,
                    matchedRule = adState.matchedRule ?: "Heuristic",
                    actionTaken = actionTaken,
                    skipAttempted = adState.skipAttempted,
                    skipSucceeded = skipSucceeded,
                    durationMutedMs = durationMs,
                    timestampMs = System.currentTimeMillis()
                )
            )
        }

        _snapshot.update {
            val hasAny = PermissionHelper.hasNotificationListenerAccess(context) ||
                PermissionHelper.hasAccessibilityServiceAccess(context)
            val nextState = when {
                !currentPrefs.isProtectionEnabled -> ProtectionState.Disarmed
                !hasAny -> ProtectionState.NeedsPermission
                nextMusicTrack != null -> ProtectionState.MonitoringMusic(nextMusicTrack)
                else -> ProtectionState.WaitingForSpotify
            }
            it.copy(
                state = nextState,
                isAudioCurrentlyMuted = audioController.isStreamCurrentlyMuted(),
                currentVolumePercent = audioController.getCurrentVolumePercent(),
                lastSkipStatus = if (skipSucceeded) "Ad skipped cleanly" else null
            )
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun showMutedNotification(skipTriggered: Boolean, sourceApp: MediaSourceApp) {
        if (!currentPrefs.showStatusNotification) return
        if (!PermissionHelper.hasPostNotificationsPermission(context)) return

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val unmuteIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, MuteActionReceiver::class.java).apply {
                action = MuteActionReceiver.ACTION_UNMUTE_NOW
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (skipTriggered) {
            context.getString(R.string.notification_muted_skip_text)
        } else {
            context.getString(R.string.notification_muted_text)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
            .setContentTitle("${sourceApp.shortLabel} ad muted")
            .setContentText(bodyText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                context.getString(R.string.notification_action_unmute),
                unmuteIntent
            )
            .build()

        runCatching { notificationManager?.notify(NOTIFICATION_ID, notification) }
    }

    private fun dismissStatusNotification() {
        runCatching { notificationManager?.cancel(NOTIFICATION_ID) }
    }

    companion object {
        private const val CHANNEL_ID = "mutebeat_status_channel"
        private const val NOTIFICATION_ID = 4108
    }
}
