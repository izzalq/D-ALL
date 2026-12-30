package com.example.dl_all.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dl_all.DlAllApp
import com.example.dl_all.data.worker.DownloadWorker
import com.example.dl_all.domain.model.AppNotification
import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.CliLogEntry
import com.example.dl_all.domain.model.DownloadStatus
import com.example.dl_all.domain.model.DownloadTask
import com.example.dl_all.domain.model.MediaFormat
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.domain.model.NetworkRule
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.domain.model.ThemeMode
import com.example.dl_all.domain.model.UrlValidationResult
import com.example.dl_all.domain.model.UserPreferences
import com.example.dl_all.domain.model.VideoQuality
import com.example.dl_all.domain.parser.UrlValidatorAndParser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val preferences: UserPreferences = UserPreferences(),
    val preferencesLoaded: Boolean = false,
    val urlInput: String = "",
    val detectedPlatform: Platform? = null,
    val validationError: String? = null,
    val isExtracting: Boolean = false,
    val mediaQueue: List<MediaItem> = emptyList(),
    val pendingSingleItem: MediaItem? = null,
    val tasks: List<DownloadTask> = emptyList(),
    val cliLogs: List<CliLogEntry> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val activeInspectStatus: String = "Ready — awaiting link",
    val activeMonitorPlatform: Platform? = null,
    val storageDisplayPath: String = "Download/DL-ALL/",
    val showCellularPrompt: Boolean = false,
    val pendingSingleItemForCellular: MediaItem? = null,
    val pendingFormatForCellular: MediaFormat? = null
) {
    val activeDownloadCount: Int
        get() = tasks.count { it.status == DownloadStatus.ACTIVE || it.status == DownloadStatus.QUEUED }

    val unreadNotifications: Int
        get() = notifications.count { !it.isRead }
}

private data class LocalUiState(
    val urlInput: String = "",
    val detectedPlatform: Platform? = null,
    val validationError: String? = null,
    val showCellularPrompt: Boolean = false,
    val pendingSingleItemForCellular: MediaItem? = null,
    val pendingFormatForCellular: MediaFormat? = null
)

private data class RepoSnapshot(
    val mediaQueue: List<MediaItem>,
    val pendingSingleItem: MediaItem?,
    val tasks: List<DownloadTask>,
    val cliLogs: List<CliLogEntry>,
    val notifications: List<AppNotification>,
    val isExtracting: Boolean,
    val activeMonitorPlatform: Platform?,
    val activeInspectStatus: String
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DlAllApp
    private val prefsRepo = app.container.preferencesRepository
    private val downloadRepo = app.container.downloadRepository
    val storageDisplayPath: String = app.container.mediaStoreWriter.displayPath

    private val localState = MutableStateFlow(LocalUiState())

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val prefsLoaded = MutableStateFlow(false)

    private val repoMetaFlow = combine(
        downloadRepo.isExtracting,
        downloadRepo.activeDetectedPlatform,
        downloadRepo.activeInspectStatus,
        downloadRepo.pendingSingleItem
    ) { extracting, platform, status, pendingSingle ->
        RepoMeta(extracting, platform, status, pendingSingle)
    }

    private val repoSnapshotFlow = combine(
        downloadRepo.mediaQueue,
        downloadRepo.tasks,
        downloadRepo.cliLogs,
        downloadRepo.notifications,
        repoMetaFlow
    ) { queue, tasks, logs, notifications, meta ->
        RepoSnapshot(
            mediaQueue = queue,
            pendingSingleItem = meta.pendingSingle,
            tasks = tasks,
            cliLogs = logs,
            notifications = notifications,
            isExtracting = meta.extracting,
            activeMonitorPlatform = meta.platform,
            activeInspectStatus = meta.status
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        prefsRepo.preferencesFlow,
        prefsLoaded,
        localState,
        repoSnapshotFlow
    ) { prefs, loaded, local, repo ->
        MainUiState(
            preferences = prefs,
            preferencesLoaded = loaded,
            urlInput = local.urlInput,
            detectedPlatform = local.detectedPlatform,
            validationError = local.validationError,
            isExtracting = repo.isExtracting,
            mediaQueue = repo.mediaQueue,
            pendingSingleItem = repo.pendingSingleItem,
            tasks = repo.tasks,
            cliLogs = repo.cliLogs,
            notifications = repo.notifications,
            activeInspectStatus = repo.activeInspectStatus,
            activeMonitorPlatform = repo.activeMonitorPlatform,
            storageDisplayPath = storageDisplayPath,
            showCellularPrompt = local.showCellularPrompt,
            pendingSingleItemForCellular = local.pendingSingleItemForCellular,
            pendingFormatForCellular = local.pendingFormatForCellular
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(storageDisplayPath = storageDisplayPath)
    )

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect {
                if (!prefsLoaded.value) prefsLoaded.value = true
            }
        }
    }

    fun onUrlInputChange(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            clearDashboard()
            return
        }

        val validation = UrlValidatorAndParser.validate(trimmed)
        when (validation) {
            is UrlValidationResult.Valid -> {
                localState.update {
                    it.copy(
                        urlInput = raw,
                        detectedPlatform = validation.platform,
                        validationError = null
                    )
                }
                downloadRepo.setDetectedPlatform(validation.platform)
            }

            is UrlValidationResult.Invalid -> {
                val looksComplete = trimmed.contains("://") || trimmed.contains(".") || trimmed.length > 16
                localState.update {
                    it.copy(
                        urlInput = raw,
                        detectedPlatform = null,
                        validationError = if (looksComplete) validation.reason else null
                    )
                }
            }
        }
    }

    fun onPasteAndDetect(pasted: String) {
        onUrlInputChange(pasted)
        val validation = UrlValidatorAndParser.validate(pasted.trim())
        if (validation is UrlValidationResult.Valid) {
            submitUrl()
        }
    }

    fun submitUrl() {
        val input = localState.value.urlInput.trim()
        val validation = UrlValidatorAndParser.validate(input)
        when (validation) {
            is UrlValidationResult.Invalid -> {
                localState.update { it.copy(validationError = validation.reason, detectedPlatform = null) }
                _toastMessage.tryEmit(validation.reason)
            }

            is UrlValidationResult.Valid -> {
                localState.update {
                    it.copy(
                        urlInput = validation.normalizedUrl,
                        detectedPlatform = validation.platform,
                        validationError = null
                    )
                }
                viewModelScope.launch {
                    val prefs = uiState.value.preferences
                    val result = downloadRepo.extractUrl(
                        url = validation.normalizedUrl,
                        platform = validation.platform,
                        defaultVideoQuality = prefs.defaultVideoQuality,
                        defaultAudioQuality = prefs.defaultAudioQuality
                    )
                    result.onSuccess { extraction ->
                        if (extraction.isMultiple) {
                            _toastMessage.tryEmit("Detected ${extraction.items.size} items in ${extraction.platform.displayName}")
                        }
                    }.onFailure { err ->
                        localState.update { it.copy(validationError = err.message) }
                    }
                }
            }
        }
    }

    /**
     * Resets the Dashboard back to the clean empty state.
     */
    fun clearDashboard() {
        localState.update {
            it.copy(
                urlInput = "",
                detectedPlatform = null,
                validationError = null,
                showCellularPrompt = false,
                pendingSingleItemForCellular = null,
                pendingFormatForCellular = null
            )
        }
        downloadRepo.clearDashboardResults()
    }

    /**
     * Handles incoming ACTION_SEND text/plain Share Intent from external social apps.
     */
    fun handleSharedText(sharedText: String?) {
        val extracted = UrlValidatorAndParser.extractUrlFromSharedText(sharedText) ?: return
        onPasteAndDetect(extracted)
    }

    fun selectMediaFormat(itemId: String, format: MediaFormat) {
        downloadRepo.updateItemFormat(itemId, format)
    }

    fun selectPendingSingleFormat(format: MediaFormat) {
        downloadRepo.updatePendingSingleFormat(format)
    }

    fun dismissPendingSingleItem() {
        downloadRepo.clearPendingSingleItem()
    }

    fun removeMediaItem(itemId: String) {
        downloadRepo.removeMediaItem(itemId)
    }

    fun downloadSingleItem(item: MediaItem, format: MediaFormat, allowCellularOverride: Boolean = false): Boolean {
        val prefs = uiState.value.preferences
        val shouldWarnCellular = prefs.networkRule == NetworkRule.WIFI_ONLY &&
            !allowCellularOverride &&
            DownloadWorker.isOnCellular(app)

        if (shouldWarnCellular) {
            localState.update {
                it.copy(
                    showCellularPrompt = true,
                    pendingSingleItemForCellular = item,
                    pendingFormatForCellular = format
                )
            }
            return false
        }

        downloadRepo.clearPendingSingleItem()
        downloadRepo.enqueueDownload(
            item = item,
            format = format,
            videoQuality = prefs.defaultVideoQuality,
            audioQuality = prefs.defaultAudioQuality,
            allowCellularOverride = allowCellularOverride
        )
        // If this came from the single-item flow (not a multi-item batch), clean up the input bar
        if (uiState.value.mediaQueue.isEmpty()) {
            clearDashboard()
        }
        _toastMessage.tryEmit("Queued ${format.extension.uppercase()}: ${item.title}")
        return true
    }

    fun downloadAll(allowCellularOverride: Boolean = false): Boolean {
        val prefs = uiState.value.preferences
        val shouldWarnCellular = prefs.networkRule == NetworkRule.WIFI_ONLY &&
            !allowCellularOverride &&
            DownloadWorker.isOnCellular(app)

        if (shouldWarnCellular) {
            localState.update {
                it.copy(
                    showCellularPrompt = true,
                    pendingSingleItemForCellular = null,
                    pendingFormatForCellular = null
                )
            }
            return false
        }

        val count = downloadRepo.enqueueAll(
            videoQuality = prefs.defaultVideoQuality,
            audioQuality = prefs.defaultAudioQuality,
            allowCellularOverride = allowCellularOverride
        )
        if (count > 0) {
            clearDashboard()
            _toastMessage.tryEmit("Started batch download ($count files)")
            return true
        }
        return false
    }

    fun confirmCellularOverride() {
        val pendingItem = localState.value.pendingSingleItemForCellular
        val pendingFormat = localState.value.pendingFormatForCellular
        localState.update {
            it.copy(
                showCellularPrompt = false,
                pendingSingleItemForCellular = null,
                pendingFormatForCellular = null
            )
        }
        if (pendingItem != null && pendingFormat != null) {
            downloadSingleItem(pendingItem, pendingFormat, allowCellularOverride = true)
        } else {
            downloadAll(allowCellularOverride = true)
        }
    }

    fun dismissCellularPrompt() {
        localState.update {
            it.copy(
                showCellularPrompt = false,
                pendingSingleItemForCellular = null,
                pendingFormatForCellular = null
            )
        }
    }

    fun pauseTask(taskId: String) = downloadRepo.pauseTask(taskId)
    fun resumeTask(taskId: String, allowCellularOverride: Boolean) = downloadRepo.resumeTask(taskId, allowCellularOverride)
    fun removeTask(taskId: String) = downloadRepo.removeTask(taskId)
    fun overrideAllWaitingForWifi() = downloadRepo.resumeAllWaitingForWifi(allowCellularOverride = true)

    fun clearLogs() = downloadRepo.clearLogs()
    fun markNotificationsRead() = downloadRepo.markAllNotificationsRead()
    fun clearNotifications() = downloadRepo.clearNotifications()

    fun completeOnboarding(
        videoQuality: VideoQuality,
        audioQuality: AudioQuality,
        networkRule: NetworkRule,
        advancedSyncedOpen: Boolean
    ) {
        viewModelScope.launch {
            prefsRepo.completeOnboarding(
                videoQuality = videoQuality,
                audioQuality = audioQuality,
                networkRule = networkRule,
                advancedSyncedOpen = advancedSyncedOpen
            )
        }
    }

    fun rerunOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingCompleted(false) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setVideoQuality(quality: VideoQuality) {
        viewModelScope.launch { prefsRepo.setVideoQuality(quality) }
    }

    fun setAudioQuality(quality: AudioQuality) {
        viewModelScope.launch { prefsRepo.setAudioQuality(quality) }
    }

    fun setNetworkRule(rule: NetworkRule) {
        viewModelScope.launch { prefsRepo.setNetworkRule(rule) }
    }

    private data class RepoMeta(
        val extracting: Boolean,
        val platform: Platform?,
        val status: String,
        val pendingSingle: MediaItem?
    )
}
