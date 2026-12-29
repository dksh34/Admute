package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SponsorAction
import com.example.data.SponsorCategory
import com.example.data.SponsorLoadStatus
import com.example.data.SponsorSegment
import com.example.ui.MuteBeatUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTrackTime
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SponsorsScreen(
    uiState: MuteBeatUiState,
    onLoadVideo: (String) -> Unit,
    onClearVideo: () -> Unit,
    onSkipSegmentNow: (SponsorSegment) -> Unit,
    onToggleSponsorSkip: (Boolean) -> Unit,
    onSetSponsorAction: (SponsorAction) -> Unit,
    onToggleCategory: (SponsorCategory) -> Unit,
    onSetMinDurationSec: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val prefs = uiState.preferences
    val session = uiState.engine.sponsorSession
    val clipboard = LocalClipboardManager.current

    var urlInput by rememberSaveable { mutableStateOf("") }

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
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Sponsor Skip",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground
                        )
                        Text(
                            text = "Powered by SponsorBlock hash-prefix API",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (prefs.sponsorSkipEnabled) "Active" else "Off",
                        accent = if (prefs.sponsorSkipEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                    )
                }
            }

            // Master Toggle Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FastForward,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Skip YouTube Sponsors",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "Seeks past paid reads, intros, and promos during YouTube playback.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.sponsorSkipEnabled,
                                onCheckedChange = onToggleSponsorSkip,
                                modifier = Modifier.testTag("sponsor_skip_enabled_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SponsorAction.entries.forEach { action ->
                                FilterChip(
                                    selected = prefs.sponsorDefaultAction == action,
                                    onClick = { onSetSponsorAction(action) },
                                    label = { Text(action.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colorScheme.primaryContainer,
                                        selectedLabelColor = colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("sponsor_action_${action.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Load YouTube Video URL / ID Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Load YouTube Video",
                            subtitle = "Paste a URL, Video ID, or share straight from YouTube"
                        )

                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            placeholder = { Text("https://youtu.be/... or 11-char ID") },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            trailingIcon = {
                                if (urlInput.isNotEmpty()) {
                                    IconButton(onClick = { urlInput = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear URL")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sponsor_url_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val pasted = clipboard.getText()?.text.orEmpty().trim()
                                    if (pasted.isNotEmpty()) {
                                        urlInput = pasted
                                        onLoadVideo(pasted)
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("paste_sponsor_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_paste_link))
                            }

                            Button(
                                onClick = { onLoadVideo(urlInput) },
                                enabled = urlInput.isNotBlank() && session.status !is SponsorLoadStatus.Loading,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("load_sponsor_segments_button")
                            ) {
                                Text(stringResource(R.string.action_fetch_segments))
                            }
                        }

                        // Share Hint
                        Surface(
                            color = colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.sponsor_share_tip),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Active Video & Sponsor Timeline Card
            if (session.status !is SponsorLoadStatus.Idle) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.surface,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Video ${session.activeVideoId.orEmpty()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colorScheme.onSurface
                                    )
                                    val statusSubtitle = when (val st = session.status) {
                                        is SponsorLoadStatus.Loading -> "Checking SponsorBlock…"
                                        is SponsorLoadStatus.Loaded ->
                                            "${st.segmentCount} segments • ${session.skippedCountInVideo} skipped"
                                        is SponsorLoadStatus.Empty -> "No segments submitted yet"
                                        is SponsorLoadStatus.Error -> st.message
                                        SponsorLoadStatus.Idle -> ""
                                    }
                                    Text(
                                        text = statusSubtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (session.status is SponsorLoadStatus.Error) {
                                            colorScheme.error
                                        } else {
                                            colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                IconButton(onClick = onClearVideo) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close loaded video")
                                }
                            }

                            AnimatedVisibility(visible = session.status is SponsorLoadStatus.Loading) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp
                                    )
                                }
                            }

                            if (session.segments.isNotEmpty()) {
                                SponsorTimelineBar(
                                    segments = session.segments,
                                    enabledCategories = prefs.enabledSponsorCategories,
                                    videoDurationMs = session.videoDurationMs,
                                    currentPositionMs = session.currentPositionMs
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatTrackTime(session.currentPositionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatTrackTime(session.videoDurationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Segment Rows
                if (session.segments.isNotEmpty()) {
                    items(items = session.segments, key = { it.uuid }) { segment ->
                        val isEnabled = segment.category in prefs.enabledSponsorCategories
                        val isActiveNow = session.activeSegmentUuid == segment.uuid
                        SponsorSegmentRow(
                            segment = segment,
                            isEnabled = isEnabled,
                            isActiveNow = isActiveNow,
                            onSkipNow = { onSkipSegmentNow(segment) }
                        )
                    }
                }
            }

            // Categories Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Sponsor Categories",
                            subtitle = "${prefs.enabledSponsorCategories.size} of ${SponsorCategory.entries.size} enabled"
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SponsorCategory.entries.forEach { category ->
                                val selected = category in prefs.enabledSponsorCategories
                                val catColor = Color(category.colorHex)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onToggleCategory(category) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) catColor else colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                        )
                                    },
                                    label = { Text(category.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = catColor.copy(alpha = 0.16f),
                                        selectedLabelColor = colorScheme.onSurface
                                    ),
                                    modifier = Modifier.testTag("sponsor_cat_${category.apiKey}")
                                )
                            }
                        }

                        HorizontalDivider(color = colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Minimum Segment Length",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = if (prefs.sponsorMinDurationSec == 0) "Any" else "${prefs.sponsorMinDurationSec}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.primary
                                )
                            }
                            Text(
                                text = "Ignore short segments below this duration.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = prefs.sponsorMinDurationSec.toFloat(),
                                onValueChange = { onSetMinDurationSec(it.roundToInt().coerceIn(0, 15)) },
                                valueRange = 0f..15f
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = "Privacy-preserving lookup: only the first 4 characters of each video ID's SHA-256 hash are sent to sponsor.ajay.app.",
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

@Composable
private fun SponsorTimelineBar(
    segments: List<SponsorSegment>,
    enabledCategories: Set<SponsorCategory>,
    videoDurationMs: Long,
    currentPositionMs: Long
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val markerColor = MaterialTheme.colorScheme.onSurface
    val totalMs = videoDurationMs.coerceAtLeast(segments.maxOfOrNull { it.endMs } ?: 1L)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val barHeight = size.height
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = Size(size.width, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
        )

        for (seg in segments) {
            val startRatio = (seg.startMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            val endRatio = (seg.endMs.toFloat() / totalMs.toFloat()).coerceIn(startRatio, 1f)
            val segWidth = ((endRatio - startRatio) * size.width).coerceAtLeast(4.dp.toPx())
            val color = Color(seg.category.colorHex).copy(
                alpha = if (seg.category in enabledCategories) 0.95f else 0.28f
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(startRatio * size.width, 0f),
                size = Size(segWidth, barHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }

        if (currentPositionMs > 0L) {
            val markerX = ((currentPositionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)) * size.width
            drawCircle(
                color = markerColor,
                radius = 5.dp.toPx(),
                center = Offset(markerX, barHeight / 2f)
            )
        }
    }
}

@Composable
private fun SponsorSegmentRow(
    segment: SponsorSegment,
    isEnabled: Boolean,
    isActiveNow: Boolean,
    onSkipNow: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val catColor = Color(segment.category.colorHex)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isActiveNow) catColor.copy(alpha = 0.14f) else colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActiveNow) catColor else colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isEnabled) catColor else colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = segment.category.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isEnabled) colorScheme.onSurface else colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatTrackTime(segment.startMs)} → ${formatTrackTime(segment.endMs)} • ${(segment.durationMs / 1000L)}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onSkipNow,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_skip_now))
            }
        }
    }
}
