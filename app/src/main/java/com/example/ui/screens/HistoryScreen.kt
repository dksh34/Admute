package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AdEventEntity
import com.example.ui.HistoryFilter
import com.example.ui.MuteBeatUiState
import com.example.ui.components.MetricBlock
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDurationShort
import com.example.ui.components.formatTimestamp

@Composable
fun HistoryScreen(
    uiState: MuteBeatUiState,
    onFilterChange: (HistoryFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
    onAddRuleFromEvent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredEvents = remember(uiState.adEvents, uiState.historyFilter, uiState.historyQuery) {
        val query = uiState.historyQuery.trim().lowercase()
        uiState.adEvents.filter { event ->
            val matchesFilter = when (uiState.historyFilter) {
                HistoryFilter.ALL -> true
                HistoryFilter.SPOTIFY -> event.sourceApp.equals("Spotify", ignoreCase = true)
                HistoryFilter.YOUTUBE -> event.sourceApp.contains("YouTube", ignoreCase = true)
                HistoryFilter.SKIP_SENT -> event.skipAttempted
            }
            val matchesQuery = query.isEmpty() ||
                event.title.lowercase().contains(query) ||
                event.artist.lowercase().contains(query) ||
                event.sourceApp.lowercase().contains(query) ||
                event.matchedRule.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
    }

    val totalSavedMs = remember(uiState.adEvents) { uiState.adEvents.sumOf { it.durationMutedMs } }
    val avgDurationMs = remember(uiState.adEvents) {
        if (uiState.adEvents.isEmpty()) 0L else totalSavedMs / uiState.adEvents.size
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear ad history?") },
            text = { Text("All locally logged mute and skip events will be removed. Your detection rules will stay intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text("Clear", color = colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Ad History",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.adEvents.size} local log entries",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    if (uiState.adEvents.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = stringResource(R.string.action_clear_history),
                                tint = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (uiState.adEvents.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBlock(
                            value = formatDurationShort(totalSavedMs),
                            label = "Total silenced",
                            accent = colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBlock(
                            value = formatDurationShort(avgDurationMs),
                            label = "Avg ad length",
                            accent = colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = uiState.historyQuery,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input"),
                        placeholder = { Text("Search title, artist, or rule") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (uiState.historyQuery.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryFilter.entries.forEach { filter ->
                            val selected = uiState.historyFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterChange(filter) },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colorScheme.primaryContainer,
                                    selectedLabelColor = colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (uiState.adEvents.isEmpty()) {
                item {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_quiet_history)
                    } else {
                        null
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        color = colorScheme.surface,
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_quiet_history,
                                contentDescription = stringResource(R.string.content_desc_empty_history),
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            )
                            Text(
                                text = stringResource(R.string.empty_history_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.empty_history_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (filteredEvents.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.surface,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "No events match your current filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(items = filteredEvents, key = { it.id }) { event ->
                    AdEventCard(
                        event = event,
                        onDelete = { onDeleteItem(event.id) },
                        onAddRule = { onAddRuleFromEvent(event.title) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun AdEventCard(
    event: AdEventEntity,
    onDelete: () -> Unit,
    onAddRule: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (event.skipAttempted) Icons.Filled.SkipNext else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    label = formatDurationShort(event.durationMutedMs),
                    accent = colorScheme.secondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    label = event.sourceApp,
                    accent = colorScheme.primary
                )
                Text(
                    text = "${event.artist} • ${formatTimestamp(event.timestampMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = event.reason,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        event.actionTaken == "SPONSOR_SKIPPED" -> "SponsorBlock skipped"
                        event.actionTaken == "SPONSOR_MUTED" -> "SponsorBlock muted"
                        event.actionTaken == "SKIP_BUTTON_CLICKED" -> "Skip button tapped"
                        event.skipSucceeded -> "Skip transition detected"
                        event.skipAttempted -> "Muted • skip command sent"
                        else -> "Muted automatically"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (event.skipSucceeded ||
                        event.actionTaken == "SKIP_BUTTON_CLICKED" ||
                        event.actionTaken == "SPONSOR_SKIPPED"
                    ) {
                        colorScheme.primary
                    } else {
                        colorScheme.onSurfaceVariant
                    }
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (event.title.isNotBlank() && event.title != "Audio Advertisement") {
                        TextButton(
                            onClick = onAddRule,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Rule")
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
