package com.example.dl_all.domain.engine

import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.CliLogEntry
import com.example.dl_all.domain.model.MediaFormat
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.domain.model.VideoQuality

/**
 * Result of inspecting a URL. Distinguishes strictly between a single item
 * (1 video, audio, or photo) and multiple items (carousel, slides, or playlist).
 */
data class ExtractionResult(
    val sourceUrl: String,
    val platform: Platform,
    val items: List<MediaItem>,
    val collectionTitle: String? = null
) {
    val isMultiple: Boolean
        get() = items.size > 1
}

/**
 * Clean abstraction layer for pluggable extraction engines (e.g., yt-dlp wrapper).
 * The UI and ViewModel depend only on this interface, never on native binaries or CLI libraries.
 */
interface MediaExtractor {
    suspend fun extractMetadata(
        url: String,
        platform: Platform,
        defaultVideoQuality: VideoQuality,
        defaultAudioQuality: AudioQuality,
        onLog: (CliLogEntry) -> Unit
    ): Result<ExtractionResult>
}

data class ConversionRequest(
    val mediaItem: MediaItem,
    val format: MediaFormat,
    val requestedVideoQuality: VideoQuality,
    val requestedAudioQuality: AudioQuality,
    val startProgress: Float = 0f
)

data class ResolvedFormatSpec(
    val requestedLabel: String,
    val resolvedLabel: String,
    val fallbackApplied: Boolean,
    val totalMb: Double
)

data class ConversionProgress(
    val progress: Float,
    val downloadedMb: Double,
    val totalMb: Double,
    val speedMbps: Double,
    val etaSeconds: Int
)

/**
 * Clean abstraction layer for media downloading and transcoding (e.g., FFmpeg / yt-dlp wrapper).
 */
interface MediaConverter {
    fun resolveFormat(request: ConversionRequest): ResolvedFormatSpec

    suspend fun downloadAndConvert(
        request: ConversionRequest,
        spec: ResolvedFormatSpec,
        isPaused: () -> Boolean,
        isCancelled: () -> Boolean,
        onProgress: suspend (ConversionProgress) -> Unit,
        onLog: (CliLogEntry) -> Unit
    ): Result<ByteArray>
}

class MediaEngineException(
    val humanReadableReason: String,
    val suggestion: String,
    val errorCode: String,
    cause: Throwable? = null
) : Exception(humanReadableReason, cause)
