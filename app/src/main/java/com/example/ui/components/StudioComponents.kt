package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProtectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AnimatedShieldOrb(
    state: ProtectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val targetAccent = when (state) {
        is ProtectionState.AdMuted -> colorScheme.secondary
        is ProtectionState.NeedsPermission -> colorScheme.error
        is ProtectionState.Disarmed -> colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        is ProtectionState.MonitoringMusic,
        is ProtectionState.WaitingForSpotify -> colorScheme.primary
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 280),
        label = "shield_accent"
    )

    val isActivePulse = state is ProtectionState.MonitoringMusic || state is ProtectionState.AdMuted
    val isSoftBreath = state is ProtectionState.WaitingForSpotify

    val infiniteTransition = rememberInfiniteTransition(label = "shield_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (state is ProtectionState.AdMuted) 1400 else 2400,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )

    val orbScale by animateFloatAsState(
        targetValue = if (state is ProtectionState.Disarmed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orb_scale"
    )

    val toggleDesc = stringResource(R.string.content_desc_shield_toggle)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(164.dp)
            .semantics { contentDescription = toggleDesc }
            .testTag("shield_toggle_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.34f
            if (isActivePulse) {
                val expand = baseRadius + (size.minDimension * 0.16f) * pulseProgress
                val ringAlpha = (1f - pulseProgress) * 0.45f
                drawCircle(
                    color = accent.copy(alpha = ringAlpha),
                    radius = expand,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
            // Outer subtle halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (isSoftBreath || isActivePulse) 0.22f else 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.49f
                ),
                radius = size.minDimension * 0.49f,
                center = center
            )
            // Precision dashed/solid dial ring
            drawCircle(
                color = accent.copy(alpha = if (state is ProtectionState.Disarmed) 0.25f else 0.55f),
                radius = baseRadius + 10.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .size(106.dp)
                .scale(if (isSoftBreath) orbScale * breathScale else orbScale)
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.surfaceContainerHigh,
                            colorScheme.surfaceContainerLowest
                        )
                    )
                )
                .border(width = 2.dp, color = accent, shape = CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = accent),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            val icon = when (state) {
                is ProtectionState.AdMuted -> Icons.AutoMirrored.Filled.VolumeOff
                is ProtectionState.NeedsPermission -> Icons.Filled.Warning
                is ProtectionState.Disarmed -> Icons.Filled.PowerSettingsNew
                is ProtectionState.MonitoringMusic,
                is ProtectionState.WaitingForSpotify -> Icons.Filled.Shield
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

@Composable
fun MiniWaveformIndicator(
    isActive: Boolean,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        isMuted -> MaterialTheme.colorScheme.secondary
        isActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier.size(width = 36.dp, height = 20.dp)) {
        val bars = 5
        val barWidth = 3.dp.toPx()
        val gap = (size.width - bars * barWidth) / (bars - 1)
        val midY = size.height / 2f
        for (i in 0 until bars) {
            val heightRatio = when {
                isMuted -> 0.16f
                isActive -> (0.35f + 0.55f * ((sin(phase + i * 1.1f) + 1f) / 2f))
                else -> listOf(0.25f, 0.45f, 0.35f, 0.5f, 0.25f)[i]
            }
            val barHeight = (size.height * heightRatio).coerceAtLeast(3.dp.toPx())
            val x = i * (barWidth + gap)
            drawLine(
                color = barColor,
                start = Offset(x + barWidth / 2f, midY - barHeight / 2f),
                end = Offset(x + barWidth / 2f, midY + barHeight / 2f),
                strokeWidth = barWidth,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun MetricBlock(
    value: String,
    label: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

fun formatDurationShort(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    return when {
        totalSeconds >= 3600L -> {
            val h = totalSeconds / 3600L
            val m = (totalSeconds % 3600L) / 60L
            "${h}h ${m}m"
        }
        totalSeconds >= 60L -> {
            val m = totalSeconds / 60L
            val s = totalSeconds % 60L
            "${m}m ${s}s"
        }
        else -> "${totalSeconds}s"
    }
}

fun formatTrackTime(ms: Long): String {
    if (ms <= 0L) return "—"
    val totalSeconds = ms / 1000L
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.getDefault(), "%d:%02d", mins, secs)
}

fun formatTimestamp(ms: Long): String {
    val formatter = SimpleDateFormat("MMM d • HH:mm", Locale.getDefault())
    return formatter.format(Date(ms))
}
