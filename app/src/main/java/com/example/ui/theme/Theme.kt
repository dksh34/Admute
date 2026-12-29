package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val StudioDarkColorScheme = darkColorScheme(
    primary = MintSignal,
    onPrimary = MintOnPrimary,
    primaryContainer = MintSignalDim,
    onPrimaryContainer = MintSignal,
    secondary = AmberMute,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberMuteDim,
    onSecondaryContainer = AmberMute,
    error = CrimsonAlert,
    onError = ObsidianBg,
    errorContainer = CrimsonAlertDim,
    onErrorContainer = CrimsonAlert,
    background = ObsidianBg,
    onBackground = StudioTextPrimary,
    surface = ObsidianSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle
)

private val StudioLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = AlabasterSurface,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = MintOnPrimary,
    secondary = AmberSecondaryLight,
    onSecondary = AlabasterSurface,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = AmberOnSecondary,
    error = CrimsonAlert,
    onError = AlabasterSurface,
    background = AlabasterBg,
    onBackground = LightTextPrimary,
    surface = AlabasterSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceHighest,
    surfaceContainerHighest = AlabasterSurfaceHighest,
    outline = AlabasterOutline,
    outlineVariant = AlabasterSurfaceHigh
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MuteBeatTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) StudioDarkColorScheme else StudioLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
