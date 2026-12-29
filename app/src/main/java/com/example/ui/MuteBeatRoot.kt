package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.PermissionHelper
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SponsorsScreen
import com.example.ui.theme.MuteBeatTheme

enum class MuteBeatTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SHIELD("shield", R.string.nav_shield, Icons.Filled.Shield, Icons.Outlined.Shield),
    SPONSORS("sponsors", R.string.nav_sponsors, Icons.Filled.FastForward, Icons.Outlined.FastForward),
    HISTORY("history", R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    RULES("rules", R.string.nav_rules, Icons.Filled.Rule, Icons.Outlined.Rule),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun MuteBeatRoot(
    viewModel: MuteBeatViewModel,
    initialTabRequest: Int = 0,
    openSponsorsTrigger: Int = 0
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable {
        mutableStateOf(MuteBeatTab.entries.getOrElse(initialTabRequest) { MuteBeatTab.SHIELD })
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(openSponsorsTrigger) {
        if (openSponsorsTrigger > 0) {
            currentTab = MuteBeatTab.SPONSORS
        }
    }

    // Return to Shield home on back press from secondary tabs
    BackHandler(enabled = currentTab != MuteBeatTab.SHIELD) {
        currentTab = MuteBeatTab.SHIELD
    }

    LaunchedEffect(uiState.messageBanner) {
        val message = uiState.messageBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearBannerMessage()
    }

    val spotifyNotFoundMsg = stringResource(R.string.spotify_not_installed)
    val youtubeNotFoundMsg = stringResource(R.string.youtube_not_installed)

    MuteBeatTheme(themeMode = uiState.preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            MuteBeatTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            MuteBeatTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Crossfade(
                        targetState = currentTab,
                        label = "tab_crossfade",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            MuteBeatTab.SHIELD -> HomeScreen(
                                uiState = uiState,
                                onToggleProtection = viewModel::toggleProtection,
                                onToggleSpotify = viewModel::setSpotifyEnabled,
                                onToggleYouTube = viewModel::setYouTubeEnabled,
                                onToggleYouTubeMusic = viewModel::setYouTubeMusicEnabled,
                                onGrantNotificationAccess = {
                                    PermissionHelper.openNotificationListenerSettings(context)
                                },
                                onGrantAccessibilityAccess = {
                                    PermissionHelper.openAccessibilitySettings(context)
                                },
                                onOpenSpotify = {
                                    val opened = PermissionHelper.launchSpotify(context)
                                    if (!opened) {
                                        viewModel.showMessage(spotifyNotFoundMsg)
                                    }
                                },
                                onOpenYouTube = {
                                    val opened = PermissionHelper.launchYouTube(context)
                                    if (!opened) {
                                        viewModel.showMessage(youtubeNotFoundMsg)
                                    }
                                },
                                onToggleManualMute = viewModel::toggleManualMute,
                                onUnmuteNow = viewModel::unmuteNow,
                                onFlagTrackAsRule = viewModel::flagCurrentTrackAsRule
                            )

                            MuteBeatTab.SPONSORS -> SponsorsScreen(
                                uiState = uiState,
                                onLoadVideo = { viewModel.loadSponsorVideo(it) },
                                onClearVideo = viewModel::clearSponsorSession,
                                onSkipSegmentNow = viewModel::skipSponsorSegmentNow,
                                onToggleSponsorSkip = viewModel::setSponsorSkipEnabled,
                                onSetSponsorAction = viewModel::setSponsorDefaultAction,
                                onToggleCategory = viewModel::toggleSponsorCategory,
                                onSetMinDurationSec = viewModel::setSponsorMinDurationSec
                            )

                            MuteBeatTab.HISTORY -> HistoryScreen(
                                uiState = uiState,
                                onFilterChange = viewModel::setHistoryFilter,
                                onQueryChange = viewModel::setHistoryQuery,
                                onDeleteItem = viewModel::deleteHistoryItem,
                                onClearAll = viewModel::clearHistory,
                                onAddRuleFromEvent = viewModel::flagCurrentTrackAsRule
                            )

                            MuteBeatTab.RULES -> RulesScreen(
                                uiState = uiState,
                                onAddRule = viewModel::addCustomRule,
                                onToggleRule = viewModel::toggleRule,
                                onDeleteRule = viewModel::deleteCustomRule,
                                onToggleStrictShortClip = viewModel::setStrictShortClipDetection,
                                onTesterTitleChange = viewModel::updateTesterTitle,
                                onTesterArtistChange = viewModel::updateTesterArtist
                            )

                            MuteBeatTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onSetMuteMethod = viewModel::setMuteMethod,
                                onSetAutoSkip = viewModel::setAutoSkipEnabled,
                                onSetYouTubeAutoClickSkip = viewModel::setYouTubeAutoClickSkip,
                                onSetSkipRetryDelayMs = viewModel::setSkipRetryDelayMs,
                                onSetUnmuteDelayMs = viewModel::setUnmuteDelayMs,
                                onSetFadeRestore = viewModel::setFadeRestoreEnabled,
                                onSetSafetyTimeoutSec = viewModel::setSafetyTimeoutSec,
                                onSetShowStatusNotification = viewModel::setShowStatusNotification,
                                onSetThemeMode = viewModel::setThemeMode,
                                onRunSelfTest = viewModel::runAudioMuteSelfTest,
                                onOpenNotificationAccess = {
                                    PermissionHelper.openNotificationListenerSettings(context)
                                },
                                onOpenAccessibilityAccess = {
                                    PermissionHelper.openAccessibilitySettings(context)
                                },
                                onOpenBatterySettings = {
                                    PermissionHelper.openBatteryOptimizationSettings(context)
                                },
                                onShowMessage = viewModel::showMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
