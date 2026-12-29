package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaSourceApp
import com.example.data.ProtectionState
import com.example.ui.MuteBeatUiState
import com.example.ui.components.AnimatedShieldOrb
import com.example.ui.components.MetricBlock
import com.example.ui.components.MiniWaveformIndicator
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDurationShort
import com.example.ui.components.formatTrackTime

@Composable
fun HomeScreen(
    uiState: MuteBeatUiState,
    onToggleProtection: () -> Unit,
    onToggleSpotify: (Boolean) -> Unit,
    onToggleYouTube: (Boolean) -> Unit,
    onToggleYouTubeMusic: (Boolean) -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onGrantAccessibilityAccess: () -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenYouTube: () -> Unit,
    onToggleManualMute: () -> Unit,
    onUnmuteNow: () -> Unit,
    onFlagTrackAsRule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val engine = uiState.engine
    val prefs = uiState.preferences
    val state = engine.state
    val colorScheme = MaterialTheme.colorScheme

    val totalMutedCount = uiState.adEvents.size
    val totalSavedMs = uiState.adEvents.sumOf { it.durationMutedMs }
    val totalSkipsSent = uiState.adEvents.count { it.skipAttempted }

    val needsYouTubeAccessibility = (prefs.youtubeEnabled || prefs.youtubeMusicEnabled) &&
        !engine.hasAccessibilityAccess

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Studio Wordmark Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground
                        )
                        val serviceText = when {
                            engine.hasNotificationAccess && engine.hasAccessibilityAccess ->
                                "Spotify + YouTube active • ${engine.currentVolumePercent}% vol"
                            engine.hasNotificationAccess ->
                                "Media listener active • ${engine.currentVolumePercent}% vol"
                            engine.hasAccessibilityAccess ->
                                "YouTube skipper active • ${engine.currentVolumePercent}% vol"
                            else -> "Spotify & YouTube ad guard"
                        }
                        Text(
                            text = serviceText,
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    val pillLabel = when (state) {
                        is ProtectionState.AdMuted -> "${state.sourceApp.shortLabel} Muted"
                        is ProtectionState.NeedsPermission -> "Setup"
                        is ProtectionState.Disarmed -> "Paused"
                        is ProtectionState.MonitoringMusic -> "Live"
                        is ProtectionState.WaitingForSpotify -> "Armed"
                    }
                    val pillColor = when (state) {
                        is ProtectionState.AdMuted -> colorScheme.secondary
                        is ProtectionState.NeedsPermission -> colorScheme.error
                        is ProtectionState.Disarmed -> colorScheme.onSurfaceVariant
                        is ProtectionState.MonitoringMusic,
                        is ProtectionState.WaitingForSpotify -> colorScheme.primary
                    }
                    StatusPill(label = pillLabel, accent = pillColor)
                }
            }

            // Hero Active Protection Card with generated dark studio acoustic artwork
            item {
                val previewBanner = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_studio_wave_banner)
                } else {
                    null
                }
                val accentBorder = when (state) {
                    is ProtectionState.AdMuted -> colorScheme.secondary.copy(alpha = 0.5f)
                    is ProtectionState.NeedsPermission -> colorScheme.error.copy(alpha = 0.4f)
                    is ProtectionState.Disarmed -> colorScheme.outlineVariant
                    is ProtectionState.MonitoringMusic,
                    is ProtectionState.WaitingForSpotify -> colorScheme.primary.copy(alpha = 0.35f)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, accentBorder)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_studio_wave_banner,
                            contentDescription = stringResource(R.string.content_desc_hero_banner),
                            placeholder = previewBanner,
                            error = previewBanner,
                            contentScale = ContentScale.Crop,
                            alpha = 0.55f,
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(28.dp))
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            colorScheme.surface.copy(alpha = 0.65f),
                                            colorScheme.surface.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedShieldOrb(
                                state = state,
                                onClick = {
                                    if (state is ProtectionState.NeedsPermission) {
                                        onGrantNotificationAccess()
                                    } else {
                                        onToggleProtection()
                                    }
                                }
                            )

                            val headline = when (state) {
                                is ProtectionState.NeedsPermission -> stringResource(R.string.status_needs_permission)
                                is ProtectionState.Disarmed -> stringResource(R.string.status_disarmed)
                                is ProtectionState.WaitingForSpotify -> stringResource(R.string.status_waiting)
                                is ProtectionState.MonitoringMusic ->
                                    "${state.track.sourceApp.shortLabel} protected"
                                is ProtectionState.AdMuted -> if (state.skipButtonClicked) {
                                    "${state.sourceApp.shortLabel} ad skipped"
                                } else if (state.skipAttempted) {
                                    "${state.sourceApp.shortLabel} ad muted • Skip sent"
                                } else {
                                    "${state.sourceApp.shortLabel} ad muted"
                                }
                            }
                            val subtitle = when (state) {
                                is ProtectionState.NeedsPermission -> stringResource(R.string.status_needs_permission_sub)
                                is ProtectionState.Disarmed -> stringResource(R.string.status_disarmed_sub)
                                is ProtectionState.WaitingForSpotify -> stringResource(R.string.status_waiting_sub)
                                is ProtectionState.MonitoringMusic -> stringResource(R.string.status_music_sub)
                                is ProtectionState.AdMuted -> if (state.isManualOverride) {
                                    "Manual mute active • saved volume ${state.savedVolumePercent}%"
                                } else {
                                    "${state.reason} • restoring ${state.savedVolumePercent}% after ad"
                                }
                            }

                            Text(
                                text = headline,
                                style = MaterialTheme.typography.headlineSmall,
                                color = when (state) {
                                    is ProtectionState.AdMuted -> colorScheme.secondary
                                    is ProtectionState.NeedsPermission -> colorScheme.error
                                    else -> colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            // Primary Hero Action Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                            ) {
                                when (state) {
                                    is ProtectionState.NeedsPermission -> {
                                        Button(
                                            onClick = onGrantNotificationAccess,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colorScheme.primary,
                                                contentColor = colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("grant_permission_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Notifications", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = onGrantAccessibilityAccess,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("grant_accessibility_hero_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AccessibilityNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("YouTube Skip", maxLines = 1)
                                        }
                                    }

                                    is ProtectionState.AdMuted -> {
                                        Button(
                                            onClick = onUnmuteNow,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colorScheme.secondary,
                                                contentColor = colorScheme.onSecondary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("unmute_now_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.action_unmute_now))
                                        }
                                    }

                                    else -> {
                                        Button(
                                            onClick = onOpenSpotify,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colorScheme.primary,
                                                contentColor = colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("open_spotify_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Spotify", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = onOpenYouTube,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("open_youtube_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("YouTube", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = onToggleManualMute,
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("manual_mute_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                                                contentDescription = stringResource(R.string.action_manual_mute),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Protected Apps Toggle Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Protected Apps",
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = prefs.spotifyEnabled,
                            onClick = { onToggleSpotify(!prefs.spotifyEnabled) },
                            label = { Text(MediaSourceApp.SPOTIFY.shortLabel, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_app_spotify")
                        )
                        FilterChip(
                            selected = prefs.youtubeEnabled,
                            onClick = { onToggleYouTube(!prefs.youtubeEnabled) },
                            label = { Text(MediaSourceApp.YOUTUBE.shortLabel, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_app_youtube")
                        )
                        FilterChip(
                            selected = prefs.youtubeMusicEnabled,
                            onClick = { onToggleYouTubeMusic(!prefs.youtubeMusicEnabled) },
                            label = { Text(MediaSourceApp.YOUTUBE_MUSIC.shortLabel, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_app_yt_music")
                        )
                    }
                }
            }

            // YouTube Accessibility Setup Callout (only shown when YouTube/YT Music enabled & access missing)
            if (needsYouTubeAccessibility) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccessibilityNew,
                                    contentDescription = null,
                                    tint = colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Enable YouTube Auto-Skip & Mute",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.youtube_accessibility_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onGrantAccessibilityAccess,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colorScheme.secondary,
                                    contentColor = colorScheme.onSecondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("enable_youtube_skip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.action_enable_youtube_skip))
                            }
                        }
                    }
                }
            }

            // Protection Summary Metrics (real Room DB totals only)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricBlock(
                        value = totalMutedCount.toString(),
                        label = "Ads muted",
                        accent = if (totalMutedCount > 0) colorScheme.secondary else colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBlock(
                        value = formatDurationShort(totalSavedMs),
                        label = "Quiet time",
                        accent = if (totalSavedMs > 0L) colorScheme.primary else colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBlock(
                        value = totalSkipsSent.toString(),
                        label = "Skips triggered",
                        accent = colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Media Session Monitor Card
            item {
                val track = engine.lastTrack
                val detection = engine.lastDetection
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Live Session Monitor",
                            subtitle = track?.let { "${it.sourceApp.label} • ${it.source}" }
                                ?: "Waiting for Spotify or YouTube",
                            trailing = {
                                MiniWaveformIndicator(
                                    isActive = track?.isPlaying == true && state is ProtectionState.MonitoringMusic,
                                    isMuted = state is ProtectionState.AdMuted
                                )
                            }
                        )

                        if (track == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colorScheme.surfaceContainer)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "No active media detected yet. Start playing Spotify, YouTube, or YouTube Music to monitor live playback and ad overlays here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colorScheme.surfaceContainer)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = track.title.ifBlank { "(Untitled)" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatTrackTime(track.durationMs),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusPill(
                                        label = track.sourceApp.shortLabel,
                                        accent = colorScheme.primary
                                    )
                                    Text(
                                        text = listOf(track.artist, track.album)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                            .ifBlank { "No channel or artist info" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(color = colorScheme.outlineVariant)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isAd = detection?.isAd == true
                                    Icon(
                                        imageVector = if (isAd) Icons.Filled.Block else Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isAd) colorScheme.secondary else colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = detection?.reason ?: "Analyzing stream…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                AnimatedVisibility(visible = engine.lastSkipStatus != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SkipNext,
                                            contentDescription = null,
                                            tint = colorScheme.secondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = engine.lastSkipStatus.orEmpty(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            if (detection?.isAd != true && track.title.isNotBlank()) {
                                FilledTonalButton(
                                    onClick = { onFlagTrackAsRule(track.title) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("flag_track_as_rule_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.action_flag_as_rule))
                                }
                            }
                        }
                    }
                }
            }

            // Helpful Device Broadcast Status Tip
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Faster Ad Detection Tip",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.broadcast_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
