package com.example.dl_all.data.worker

import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates pause, resume, and cancel signals between the UI/Repository and WorkManager workers.
 */
object DownloadCoordinator {
    private val pausedTaskIds = ConcurrentHashMap.newKeySet<String>()
    private val cancelledTaskIds = ConcurrentHashMap.newKeySet<String>()

    fun markPaused(taskId: String) {
        pausedTaskIds.add(taskId)
    }

    fun clearPaused(taskId: String) {
        pausedTaskIds.remove(taskId)
    }

    fun isPaused(taskId: String): Boolean = pausedTaskIds.contains(taskId)

    fun markCancelled(taskId: String) {
        cancelledTaskIds.add(taskId)
        pausedTaskIds.remove(taskId)
    }

    fun clearCancelled(taskId: String) {
        cancelledTaskIds.remove(taskId)
    }

    fun isCancelled(taskId: String): Boolean = cancelledTaskIds.contains(taskId)
}
