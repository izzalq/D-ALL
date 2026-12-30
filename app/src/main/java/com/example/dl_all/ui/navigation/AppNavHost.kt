package com.example.dl_all.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.ui.components.AnimatedWaveBackdrop
import com.example.dl_all.ui.components.FloatingBottomNavBar
import com.example.dl_all.ui.components.FormatPickerSheet
import com.example.dl_all.ui.components.MainTab
import com.example.dl_all.ui.dashboard.DashboardScreen
import com.example.dl_all.ui.downloads.DownloadsScreen
import com.example.dl_all.ui.monitor.CliMonitorScreen
import com.example.dl_all.ui.notifications.NotificationsSheet
import com.example.dl_all.ui.onboarding.OnboardingScreen
import com.example.dl_all.ui.settings.SettingsScreen
import com.example.dl_all.ui.theme.DlAllTheme
import com.example.dl_all.ui.viewmodel.MainUiState
import com.example.dl_all.ui.viewmodel.MainViewModel

private object Routes {
    const val MAIN = "main"
    const val SETTINGS = "settings"
}

@Composable
fun DlAllRoot(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    val colors = DlAllTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (!uiState.preferencesLoaded) {
        AnimatedWaveBackdrop {}
        return
    }

    if (!uiState.preferences.onboardingCompleted) {
        OnboardingScreen(
            initialVideoQuality = uiState.preferences.defaultVideoQuality,
            initialAudioQuality = uiState.preferences.defaultAudioQuality,
            initialNetworkRule = uiState.preferences.networkRule,
            initialAdvancedOpen = uiState.preferences.advancedOptionSyncedOpen,
            onFinish = { video, audio, network, advancedOpen ->
                viewModel.completeOnboarding(video, audio, network, advancedOpen)
            }
        )
        return
    }

    val navController = rememberNavController()
    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var showNotifications by remember { mutableStateOf(false) }
    var batchPickedItem by remember { mutableStateOf<MediaItem?>(null) }

    // Either an auto-opened Single-Item confirmation OR a tapped item from the Multiple-Item grid
    val activeSingleItem = uiState.pendingSingleItem
    val activeBatchItem = batchPickedItem?.let { target ->
        uiState.mediaQueue.firstOrNull { it.id == target.id }
    }
    val sheetItem = activeSingleItem ?: activeBatchItem
    val isSingleFlowSheet = activeSingleItem != null

    AnimatedWaveBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.MAIN
            ) {
                composable(Routes.MAIN) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "mainTabContent"
                        ) { tab ->
                            when (tab) {
                                MainTab.DASHBOARD -> DashboardScreen(
                                    urlInput = uiState.urlInput,
                                    detectedPlatform = uiState.detectedPlatform,
                                    validationError = uiState.validationError,
                                    isExtracting = uiState.isExtracting,
                                    mediaQueue = uiState.mediaQueue,
                                    unreadNotifications = uiState.unreadNotifications,
                                    showCellularPrompt = uiState.showCellularPrompt,
                                    onUrlChange = viewModel::onUrlInputChange,
                                    onPasteAndDetect = viewModel::onPasteAndDetect,
                                    onSubmitUrl = viewModel::submitUrl,
                                    onClearAll = viewModel::clearDashboard,
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenNotifications = {
                                        viewModel.markNotificationsRead()
                                        showNotifications = true
                                    },
                                    onDownloadAll = {
                                        if (viewModel.downloadAll()) {
                                            currentTab = MainTab.DOWNLOADS
                                        }
                                    },
                                    onDownloadAllCellularOverride = {
                                        viewModel.confirmCellularOverride()
                                        currentTab = MainTab.DOWNLOADS
                                    },
                                    onDismissCellularPrompt = viewModel::dismissCellularPrompt,
                                    onMediaCardClick = { batchPickedItem = it },
                                    onQuickDownloadItem = { item ->
                                        if (viewModel.downloadSingleItem(item, item.selectedFormat)) {
                                            currentTab = MainTab.DOWNLOADS
                                        }
                                    },
                                    onRemoveItem = { viewModel.removeMediaItem(it.id) }
                                )

                                MainTab.MONITOR -> CliMonitorScreen(
                                    detectedPlatform = uiState.activeMonitorPlatform ?: uiState.detectedPlatform,
                                    inspectStatus = uiState.activeInspectStatus,
                                    isExtracting = uiState.isExtracting,
                                    activeTasks = uiState.tasks,
                                    cliLogs = uiState.cliLogs,
                                    onClearLogs = viewModel::clearLogs
                                )

                                MainTab.DOWNLOADS -> DownloadsScreen(
                                    tasks = uiState.tasks,
                                    storageDisplayPath = uiState.storageDisplayPath,
                                    onPause = viewModel::pauseTask,
                                    onResume = viewModel::resumeTask,
                                    onRemove = viewModel::removeTask,
                                    onOverrideAllWifi = viewModel::overrideAllWaitingForWifi
                                )
                            }
                        }

                        FloatingBottomNavBar(
                            currentTab = currentTab,
                            activeDownloadCount = uiState.activeDownloadCount,
                            onSelectTab = { currentTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        preferences = uiState.preferences,
                        storageDisplayPath = uiState.storageDisplayPath,
                        onSelectTheme = viewModel::setThemeMode,
                        onSelectVideoQuality = viewModel::setVideoQuality,
                        onSelectAudioQuality = viewModel::setAudioQuality,
                        onSelectNetworkRule = viewModel::setNetworkRule,
                        onRerunOnboarding = viewModel::rerunOnboarding,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.glassSurfaceStrong,
                    contentColor = colors.textPrimary
                )
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = uiState.notifications,
            onClearAll = viewModel::clearNotifications,
            onDismiss = { showNotifications = false }
        )
    }

    sheetItem?.let { item ->
        FormatPickerSheet(
            item = item,
            defaultVideoQuality = uiState.preferences.defaultVideoQuality,
            defaultAudioQuality = uiState.preferences.defaultAudioQuality,
            storageDisplayPath = uiState.storageDisplayPath,
            onSelectFormat = { format ->
                if (isSingleFlowSheet) {
                    viewModel.selectPendingSingleFormat(format)
                } else {
                    viewModel.selectMediaFormat(item.id, format)
                }
            },
            onDownloadNow = { format ->
                batchPickedItem = null
                if (viewModel.downloadSingleItem(item, format)) {
                    currentTab = MainTab.DOWNLOADS
                }
            },
            onDismiss = {
                if (isSingleFlowSheet) {
                    viewModel.dismissPendingSingleItem()
                } else {
                    batchPickedItem = null
                }
            }
        )
    }
}
