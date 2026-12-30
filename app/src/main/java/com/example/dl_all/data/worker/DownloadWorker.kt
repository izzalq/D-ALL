package com.example.dl_all.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.dl_all.DlAllApp
import com.example.dl_all.MainActivity
import com.example.dl_all.R
import com.example.dl_all.data.engine.PausedSignalException
import com.example.dl_all.domain.engine.ConversionRequest
import com.example.dl_all.domain.engine.MediaEngineException
import com.example.dl_all.domain.model.CliLogLevel
import com.example.dl_all.domain.model.DownloadStatus
import com.example.dl_all.domain.model.NetworkRule
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * Reliable background downloader using WorkManager + Foreground Service (Android 14+ dataSync type).
 * Enforces Wi-Fi-only rules, handles Pause/Resume gracefully, and saves finished media via MediaStore.
 */
class DownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val allowCellularOverride = inputData.getBoolean(KEY_ALLOW_CELLULAR_OVERRIDE, false)

        val app = applicationContext as DlAllApp
        val container = app.container
        val repo = container.downloadRepository

        val task = repo.getTaskById(taskId) ?: return Result.failure()
        val prefs = container.preferencesRepository.preferencesFlow.first()

        // Enforce Wi-Fi Only rule unless user explicitly overrode for this task.
        val enforceWifi = prefs.networkRule == NetworkRule.WIFI_ONLY && !allowCellularOverride && !task.allowCellularOverride
        if (enforceWifi && !isOnWifi(applicationContext)) {
            repo.markWaitingForWifi(taskId)
            return Result.success(workDataOf(KEY_RESULT_STATUS to DownloadStatus.WAITING_FOR_WIFI.name))
        }

        DownloadCoordinator.clearPaused(taskId)
        DownloadCoordinator.clearCancelled(taskId)

        val request = ConversionRequest(
            mediaItem = task.mediaItem,
            format = task.format,
            requestedVideoQuality = prefs.defaultVideoQuality,
            requestedAudioQuality = prefs.defaultAudioQuality,
            startProgress = task.progress
        )
        val spec = container.mediaConverter.resolveFormat(request)
        repo.markTaskActive(taskId, spec)

        // Promote to Foreground Service for reliable background execution with progress notification.
        try {
            setForeground(createForegroundInfo(taskId, task.mediaItem.title, (task.progress * 100).roundToInt(), spec.resolvedLabel))
        } catch (_: Exception) {
            // Best-effort foreground promotion when notifications are denied or restricted.
        }

        val engineResult = container.mediaConverter.downloadAndConvert(
            request = request,
            spec = spec,
            isPaused = { DownloadCoordinator.isPaused(taskId) },
            isCancelled = { DownloadCoordinator.isCancelled(taskId) },
            onProgress = { progress ->
                repo.updateTaskProgress(
                    taskId = taskId,
                    progress = progress.progress,
                    downloadedMb = progress.downloadedMb,
                    totalMb = progress.totalMb,
                    speedMbps = progress.speedMbps,
                    etaSeconds = progress.etaSeconds
                )
                setProgressAsync(workDataOf(KEY_PROGRESS to (progress.progress * 100).roundToInt()))
                try {
                    setForeground(
                        createForegroundInfo(
                            taskId = taskId,
                            title = task.mediaItem.title,
                            percent = (progress.progress * 100).roundToInt(),
                            qualityLabel = spec.resolvedLabel
                        )
                    )
                } catch (_: Exception) {
                    // Ignore foreground update failures on restricted devices.
                }
            },
            onLog = { entry ->
                repo.appendLog(entry.copy(taskId = taskId))
            }
        )

        return engineResult.fold(
            onSuccess = { bytes ->
                val writeResult = container.mediaStoreWriter.saveMedia(
                    title = task.mediaItem.title,
                    format = task.format,
                    bytes = bytes
                )
                writeResult.fold(
                    onSuccess = { uri ->
                        repo.markTaskCompleted(taskId, uri.toString(), spec.fallbackApplied, spec.resolvedLabel)
                        Result.success()
                    },
                    onFailure = { err ->
                        repo.appendLog(
                            level = CliLogLevel.ERROR,
                            message = "[mediastore] Failed to save output: ${err.message}",
                            taskId = taskId
                        )
                        repo.markTaskFailed(
                            taskId = taskId,
                            reason = "Could not save the downloaded file to device storage.",
                            suggestion = "Check available storage space and media permissions, then retry."
                        )
                        Result.failure()
                    }
                )
            },
            onFailure = { err ->
                when (err) {
                    is PausedSignalException -> {
                        repo.markTaskPaused(taskId, err.progress)
                        Result.success(workDataOf(KEY_RESULT_STATUS to DownloadStatus.PAUSED.name))
                    }

                    is MediaEngineException -> {
                        repo.markTaskFailed(
                            taskId = taskId,
                            reason = err.humanReadableReason,
                            suggestion = err.suggestion
                        )
                        Result.failure()
                    }

                    else -> {
                        repo.markTaskFailed(
                            taskId = taskId,
                            reason = err.message ?: "Unexpected error occurred during download.",
                            suggestion = "Inspect the Advanced CLI log for details and try again."
                        )
                        Result.failure()
                    }
                }
            }
        )
    }

    private fun createForegroundInfo(
        taskId: String,
        title: String,
        percent: Int,
        qualityLabel: String
    ): ForegroundInfo {
        ensureNotificationChannel(applicationContext)

        val openAppIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            taskId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText("$percent% • $qualityLabel")
            .setProgress(100, percent.coerceIn(0, 100), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationId = taskId.hashCode().and(0x7FFFFFFF).coerceAtLeast(1001)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "dl_all_downloads_channel"
        const val KEY_TASK_ID = "task_id"
        const val KEY_ALLOW_CELLULAR_OVERRIDE = "allow_cellular_override"
        const val KEY_PROGRESS = "progress"
        const val KEY_RESULT_STATUS = "result_status"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_downloads),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notification_channel_downloads_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun isOnWifi(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }

        fun isOnCellular(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
                !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }
}
