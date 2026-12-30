package com.example.dl_all.data.repository

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.dl_all.R
import com.example.dl_all.data.worker.DownloadCoordinator
import com.example.dl_all.data.worker.DownloadWorker
import com.example.dl_all.domain.engine.ConversionRequest
import com.example.dl_all.domain.engine.ExtractionResult
import com.example.dl_all.domain.engine.MediaConverter
import com.example.dl_all.domain.engine.MediaExtractor
import com.example.dl_all.domain.engine.ResolvedFormatSpec
import com.example.dl_all.domain.model.AppNotification
import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.CliLogEntry
import com.example.dl_all.domain.model.CliLogLevel
import com.example.dl_all.domain.model.DownloadStatus
import com.example.dl_all.domain.model.DownloadTask
import com.example.dl_all.domain.model.MediaFormat
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.domain.model.NotificationType
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.domain.model.VideoQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DownloadRepository(
    private val context: Context,
    private val extractor: MediaExtractor,
    private val converter: MediaConverter
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    val projectFolderName: String = context.getString(R.string.app_name)
        .replace(Regex("""[\\/:*?"<>|]"""), "_")
        .trim()
        .ifBlank { "DL-ALL" }

    val storageDisplayPath: String = "Download/$projectFolderName/"

    // Populated ONLY when a pasted URL contains multiple items (carousel / slides / playlist).
    private val _mediaQueue = MutableStateFlow<List<MediaItem>>(emptyList())
    val mediaQueue: StateFlow<List<MediaItem>> = _mediaQueue.asStateFlow()

    // Populated ONLY when a pasted URL contains a single item (triggers Confirmation Bottom Sheet).
    private val _pendingSingleItem = MutableStateFlow<MediaItem?>(null)
    val pendingSingleItem: StateFlow<MediaItem?> = _pendingSingleItem.asStateFlow()

    // Starts clean with no dummy/placeholder download history.
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _cliLogs = MutableStateFlow(seedCliLogs())
    val cliLogs: StateFlow<List<CliLogEntry>> = _cliLogs.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _isExtracting = MutableStateFlow(false)
    val isExtracting: StateFlow<Boolean> = _isExtracting.asStateFlow()

    private val _activeDetectedPlatform = MutableStateFlow<Platform?>(null)
    val activeDetectedPlatform: StateFlow<Platform?> = _activeDetectedPlatform.asStateFlow()

    private val _activeInspectStatus = MutableStateFlow("Ready — awaiting link")
    val activeInspectStatus: StateFlow<String> = _activeInspectStatus.asStateFlow()

    private fun nowTag(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    fun appendLog(entry: CliLogEntry) {
        _cliLogs.update { current ->
            (current + entry).takeLast(250)
        }
        if (entry.taskId != null) {
            _tasks.update { list ->
                list.map { task ->
                    if (task.id == entry.taskId) {
                        task.copy(cliLogs = (task.cliLogs + entry).takeLast(120))
                    } else {
                        task
                    }
                }
            }
        }
    }

    fun appendLog(level: CliLogLevel, message: String, taskId: String? = null) {
        appendLog(CliLogEntry(timestamp = nowTag(), level = level, message = message, taskId = taskId))
    }

    fun clearLogs() {
        _cliLogs.value = listOf(
            CliLogEntry(timestamp = nowTag(), level = CliLogLevel.INFO, message = "Terminal buffer cleared.")
        )
    }

    fun markAllNotificationsRead() {
        _notifications.update { list -> list.map { it.copy(isRead = true) } }
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    fun setDetectedPlatform(platform: Platform?) {
        _activeDetectedPlatform.value = platform
        _activeInspectStatus.value = if (platform != null) {
            "Detected ${platform.displayName} source — ready to inspect"
        } else {
            "Ready — awaiting link"
        }
    }

    suspend fun extractUrl(
        url: String,
        platform: Platform,
        defaultVideoQuality: VideoQuality,
        defaultAudioQuality: AudioQuality
    ): Result<ExtractionResult> {
        _isExtracting.value = true
        _activeDetectedPlatform.value = platform
        _activeInspectStatus.value = "Inspecting ${platform.displayName} metadata..."
        return try {
            val result = extractor.extractMetadata(
                url = url,
                platform = platform,
                defaultVideoQuality = defaultVideoQuality,
                defaultAudioQuality = defaultAudioQuality,
                onLog = { entry -> appendLog(entry) }
            )
            result.onSuccess { extraction ->
                if (extraction.isMultiple) {
                    // Multiple-Item Flow: show Download All? banner + 2-column grid
                    _pendingSingleItem.value = null
                    _mediaQueue.value = extraction.items
                    _activeInspectStatus.value = "Found ${extraction.items.size} items (${extraction.collectionTitle ?: platform.displayName})"
                } else {
                    // Single-Item Flow: NO banner or grid — open Confirmation Bottom Sheet
                    _mediaQueue.value = emptyList()
                    val single = extraction.items.firstOrNull()
                    _pendingSingleItem.value = single
                    _activeInspectStatus.value = single?.let { "Ready to confirm: ${it.title}" } ?: "No media found"
                }
            }.onFailure { err ->
                _mediaQueue.value = emptyList()
                _pendingSingleItem.value = null
                _activeInspectStatus.value = "Inspection failed: ${err.message}"
                addNotification(
                    type = NotificationType.ERROR,
                    title = "Link Inspection Failed",
                    message = err.message ?: "Unable to fetch metadata for this link."
                )
            }
            result
        } finally {
            _isExtracting.value = false
        }
    }

    fun clearDashboardResults() {
        _mediaQueue.value = emptyList()
        _pendingSingleItem.value = null
        _activeDetectedPlatform.value = null
        _activeInspectStatus.value = "Ready — awaiting link"
    }

    fun updatePendingSingleFormat(format: MediaFormat) {
        _pendingSingleItem.update { item -> item?.copy(selectedFormat = format) }
    }

    fun clearPendingSingleItem() {
        _pendingSingleItem.value = null
    }

    fun updateItemFormat(itemId: String, format: MediaFormat) {
        _mediaQueue.update { list ->
            list.map { item ->
                if (item.id == itemId) item.copy(selectedFormat = format) else item
            }
        }
        _pendingSingleItem.update { item ->
            if (item?.id == itemId) item.copy(selectedFormat = format) else item
        }
    }

    fun removeMediaItem(itemId: String) {
        _mediaQueue.update { list -> list.filterNot { it.id == itemId } }
    }

    fun enqueueDownload(
        item: MediaItem,
        format: MediaFormat,
        videoQuality: VideoQuality,
        audioQuality: AudioQuality,
        allowCellularOverride: Boolean = false
    ): DownloadTask {
        val requestedLabel = when (format) {
            MediaFormat.MP4 -> videoQuality.label
            MediaFormat.MP3 -> audioQuality.label
            MediaFormat.IMAGE -> "Original"
        }
        val spec = converter.resolveFormat(
            ConversionRequest(
                mediaItem = item,
                format = format,
                requestedVideoQuality = videoQuality,
                requestedAudioQuality = audioQuality
            )
        )
        val task = DownloadTask(
            mediaItem = item,
            format = format,
            requestedQualityLabel = requestedLabel,
            resolvedQualityLabel = spec.resolvedLabel,
            fallbackApplied = spec.fallbackApplied,
            status = DownloadStatus.QUEUED,
            totalMb = spec.totalMb,
            allowCellularOverride = allowCellularOverride,
            cliLogs = listOf(
                CliLogEntry(
                    timestamp = nowTag(),
                    level = CliLogLevel.INFO,
                    message = "[queue] Added \"${item.title}\" as ${format.label} (${spec.resolvedLabel}) -> $storageDisplayPath"
                )
            )
        )
        _tasks.update { list -> listOf(task) + list }
        appendLog(CliLogLevel.INFO, "[queue] Scheduled worker for ${item.title} (${format.extension.uppercase()})", task.id)
        scheduleWorker(task.id, allowCellularOverride)
        return task
    }

    fun enqueueAll(
        videoQuality: VideoQuality,
        audioQuality: AudioQuality,
        allowCellularOverride: Boolean = false
    ): Int {
        val items = _mediaQueue.value
        if (items.isEmpty()) return 0
        items.forEach { item ->
            enqueueDownload(
                item = item,
                format = item.selectedFormat,
                videoQuality = videoQuality,
                audioQuality = audioQuality,
                allowCellularOverride = allowCellularOverride
            )
        }
        _mediaQueue.value = emptyList()
        return items.size
    }

    fun pauseTask(taskId: String) {
        DownloadCoordinator.markPaused(taskId)
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId && (task.status == DownloadStatus.ACTIVE || task.status == DownloadStatus.QUEUED)) {
                    task.copy(status = DownloadStatus.PAUSED, speedMbps = 0.0, etaSeconds = 0, updatedAtMillis = System.currentTimeMillis())
                } else {
                    task
                }
            }
        }
        val title = getTaskById(taskId)?.mediaItem?.title ?: "Download"
        appendLog(CliLogLevel.WARN, "[user] Pause requested for \"$title\"", taskId)
        addNotification(
            type = NotificationType.PAUSED,
            title = "Download Paused",
            message = "\"$title\" paused. Resume anytime from Downloads.",
            relatedTaskId = taskId
        )
    }

    fun resumeTask(taskId: String, allowCellularOverride: Boolean = false) {
        DownloadCoordinator.clearPaused(taskId)
        DownloadCoordinator.clearCancelled(taskId)
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) {
                    val resetProgress = if (task.status == DownloadStatus.FAILED) 0f else task.progress
                    task.copy(
                        status = DownloadStatus.QUEUED,
                        progress = resetProgress,
                        failureReason = null,
                        failureSuggestion = null,
                        allowCellularOverride = allowCellularOverride || task.allowCellularOverride,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    task
                }
            }
        }
        val title = getTaskById(taskId)?.mediaItem?.title ?: "Download"
        appendLog(CliLogLevel.INFO, "[user] Resuming \"$title\" via WorkManager", taskId)
        scheduleWorker(taskId, allowCellularOverride)
    }

    fun resumeAllWaitingForWifi(allowCellularOverride: Boolean) {
        val waiting = _tasks.value.filter { it.status == DownloadStatus.WAITING_FOR_WIFI }
        waiting.forEach { resumeTask(it.id, allowCellularOverride = allowCellularOverride) }
    }

    fun removeTask(taskId: String) {
        DownloadCoordinator.markCancelled(taskId)
        workManager.cancelUniqueWork(uniqueWorkName(taskId))
        _tasks.update { list -> list.filterNot { it.id == taskId } }
    }

    fun getTaskById(taskId: String): DownloadTask? = _tasks.value.firstOrNull { it.id == taskId }

    fun markTaskActive(taskId: String, spec: ResolvedFormatSpec) {
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) {
                    task.copy(
                        status = DownloadStatus.ACTIVE,
                        resolvedQualityLabel = spec.resolvedLabel,
                        fallbackApplied = spec.fallbackApplied,
                        totalMb = spec.totalMb,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    task
                }
            }
        }
        _activeInspectStatus.value = "Downloading ${getTaskById(taskId)?.mediaItem?.title.orEmpty()}"
    }

    fun updateTaskProgress(
        taskId: String,
        progress: Float,
        downloadedMb: Double,
        totalMb: Double,
        speedMbps: Double,
        etaSeconds: Int
    ) {
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId && task.status != DownloadStatus.PAUSED) {
                    task.copy(
                        status = DownloadStatus.ACTIVE,
                        progress = progress,
                        downloadedMb = downloadedMb,
                        totalMb = totalMb,
                        speedMbps = speedMbps,
                        etaSeconds = etaSeconds,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    task
                }
            }
        }
    }

    fun markTaskPaused(taskId: String, progress: Float) {
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) {
                    task.copy(
                        status = DownloadStatus.PAUSED,
                        progress = progress,
                        speedMbps = 0.0,
                        etaSeconds = 0,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    task
                }
            }
        }
        _activeInspectStatus.value = "Paused — ready to resume"
    }

    fun markWaitingForWifi(taskId: String) {
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) {
                    task.copy(
                        status = DownloadStatus.WAITING_FOR_WIFI,
                        speedMbps = 0.0,
                        etaSeconds = 0,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    task
                }
            }
        }
        val title = getTaskById(taskId)?.mediaItem?.title ?: "Download"
        appendLog(CliLogLevel.WARN, "[network] Wi-Fi Only enabled. Deferred \"$title\" on cellular data.", taskId)
        addNotification(
            type = NotificationType.WIFI_HOLD,
            title = "Waiting for Wi-Fi",
            message = "\"$title\" is paused because Wi-Fi Only mode is enabled.",
            relatedTaskId = taskId
        )
    }

    fun markTaskCompleted(
        taskId: String,
        outputUri: String,
        fallbackApplied: Boolean,
        resolvedQuality: String
    ) {
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) {
                    task.copy(
                        status = DownloadStatus.COMPLETED,
                        progress = 1f,
                        downloadedMb = task.totalMb,
                        speedMbps = 0.0,
                        etaSeconds = 0,
                        outputUri = outputUri,
                        fallbackApplied = fallbackApplied,
                        resolvedQualityLabel = resolvedQuality,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    task
                }
            }
        }
        val task = getTaskById(taskId)
        val title = task?.mediaItem?.title ?: "Media"
        val noteSuffix = if (fallbackApplied) " (auto-adjusted to $resolvedQuality)" else ""
        addNotification(
            type = NotificationType.COMPLETED,
            title = "Download Complete",
            message = "\"$title\" saved to $storageDisplayPath$noteSuffix.",
            relatedTaskId = taskId
        )
        _activeInspectStatus.value = "Completed: $title"
    }

    fun markTaskFailed(taskId: String, reason: String, suggestion: String) {
        _tasks.update { list ->
            list.map { task ->
                if (task.id == taskId) {
                    task.copy(
                        status = DownloadStatus.FAILED,
                        speedMbps = 0.0,
                        etaSeconds = 0,
                        failureReason = reason,
                        failureSuggestion = suggestion,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    task
                }
            }
        }
        val title = getTaskById(taskId)?.mediaItem?.title ?: "Media"
        addNotification(
            type = NotificationType.ERROR,
            title = "Download Failed",
            message = "\"$title\" — $reason",
            relatedTaskId = taskId
        )
        _activeInspectStatus.value = "Failed: $title"
    }

    private fun scheduleWorker(taskId: String, allowCellularOverride: Boolean) {
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(
                workDataOf(
                    DownloadWorker.KEY_TASK_ID to taskId,
                    DownloadWorker.KEY_ALLOW_CELLULAR_OVERRIDE to allowCellularOverride
                )
            )
            .build()
        workManager.enqueueUniqueWork(
            uniqueWorkName(taskId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    private fun uniqueWorkName(taskId: String): String = "dl_all_task_$taskId"

    private fun addNotification(
        type: NotificationType,
        title: String,
        message: String,
        relatedTaskId: String? = null
    ) {
        _notifications.update { current ->
            listOf(
                AppNotification(
                    type = type,
                    title = title,
                    message = message,
                    timestampLabel = nowTag(),
                    isRead = false,
                    relatedTaskId = relatedTaskId
                )
            ) + current
        }
    }

    private fun seedCliLogs(): List<CliLogEntry> = listOf(
        CliLogEntry(timestamp = nowTag(), level = CliLogLevel.INFO, message = "$projectFolderName Core Monitor v1.0 initialized (engine=MockMediaEngine)"),
        CliLogEntry(timestamp = nowTag(), level = CliLogLevel.INFO, message = "Storage backend: MediaStore.Downloads → $storageDisplayPath"),
        CliLogEntry(timestamp = nowTag(), level = CliLogLevel.OK, message = "Ready. Paste a single link or a multi-item carousel/playlist link.")
    )
}
