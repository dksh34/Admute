package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DetectionRuleEntity
import com.example.data.MatchField
import com.example.ui.MuteBeatUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill

@Composable
fun RulesScreen(
    uiState: MuteBeatUiState,
    onAddRule: (String, MatchField) -> Unit,
    onToggleRule: (DetectionRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onToggleStrictShortClip: (Boolean) -> Unit,
    onTesterTitleChange: (String) -> Unit,
    onTesterArtistChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var showAddDialog by remember { mutableStateOf(false) }
    var testerExpanded by remember { mutableStateOf(false) }

    val customRules = remember(uiState.rules) { uiState.rules.filter { !it.isBuiltIn } }
    val builtInRules = remember(uiState.rules) { uiState.rules.filter { it.isBuiltIn } }

    if (showAddDialog) {
        AddRuleDialog(
            onDismiss = { showAddDialog = false },
            onSave = { pattern, field ->
                onAddRule(pattern, field)
                showAddDialog = false
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "Detection Rules",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.rules.count { it.isEnabled }} active signatures",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Strict Short-Clip Heuristic Toggle
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Strict Short-Clip Detection",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "Flag audio clips 35s or shorter when artist or album metadata is missing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.preferences.strictShortClipDetection,
                                onCheckedChange = onToggleStrictShortClip,
                                modifier = Modifier.testTag("strict_short_clip_switch")
                            )
                        }
                    }
                }

                // Interactive Rule Tester
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Science,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Live Rule Tester",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Test any track title or artist against your active rules",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { testerExpanded = !testerExpanded },
                                    modifier = Modifier.testTag("toggle_rule_tester_button")
                                ) {
                                    Icon(
                                        imageVector = if (testerExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = if (testerExpanded) "Collapse tester" else "Expand tester"
                                    )
                                }
                            }

                            AnimatedVisibility(visible = testerExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = uiState.testerTitle,
                                        onValueChange = onTesterTitleChange,
                                        label = { Text("Sample Track Title") },
                                        placeholder = { Text("e.g. Advertisement or Sponsored Mix") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tester_title_input")
                                    )
                                    OutlinedTextField(
                                        value = uiState.testerArtist,
                                        onValueChange = onTesterArtistChange,
                                        label = { Text("Sample Artist (optional)") },
                                        placeholder = { Text("e.g. Spotify") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tester_artist_input")
                                    )

                                    uiState.testerResult?.let { result ->
                                        val tint = if (result.isAd) colorScheme.secondary else colorScheme.primary
                                        Surface(
                                            color = tint.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (result.isAd) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = tint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = if (result.isAd) "Would Mute & Skip" else "Allowed as Music",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = tint
                                                    )
                                                    Text(
                                                        text = result.reason,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Custom Rules Section
                item {
                    SectionHeader(
                        title = "Custom Rules",
                        subtitle = "${customRules.size} user-defined patterns",
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (customRules.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Rule,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Tap “Add Rule” to mute recurring sponsor reads, regional ad labels, or custom keywords.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(items = customRules, key = { it.id }) { rule ->
                        RuleItemCard(
                            rule = rule,
                            onToggle = { onToggleRule(rule) },
                            onDelete = { onDeleteRule(rule.id) }
                        )
                    }
                }

                // Built-in Signatures Section
                item {
                    SectionHeader(
                        title = "Built-in Signatures",
                        subtitle = "Multilingual Spotify ad keywords",
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                items(items = builtInRules, key = { it.id }) { rule ->
                    RuleItemCard(
                        rule = rule,
                        onToggle = { onToggleRule(rule) },
                        onDelete = null
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.action_add_rule)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_rule_fab")
        )
    }
}

@Composable
private fun RuleItemCard(
    rule: DetectionRuleEntity,
    onToggle: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = rule.pattern,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (rule.isEnabled) colorScheme.onSurface else colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = rule.matchField.label,
                        accent = if (rule.isBuiltIn) colorScheme.primary else colorScheme.secondary
                    )
                }
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Switch(
                checked = rule.isEnabled,
                onCheckedChange = { onToggle() }
            )
        }
    }
}

@Composable
private fun AddRuleDialog(
    onDismiss: () -> Unit,
    onSave: (String, MatchField) -> Unit
) {
    var pattern by remember { mutableStateOf("") }
    var selectedField by remember { mutableStateOf(MatchField.ANY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Detection Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("Keyword or phrase") },
                    placeholder = { Text("e.g. Sponsored by") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_rule_pattern_input")
                )

                Text(
                    text = "Match target",
                    style = MaterialTheme.typography.labelLarge
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MatchField.entries.forEach { field ->
                        FilterChip(
                            selected = selectedField == field,
                            onClick = { selectedField = field },
                            label = { Text(field.label, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pattern, selectedField) },
                enabled = pattern.trim().length >= 2,
                modifier = Modifier.testTag("save_rule_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
