package com.example.dl_all.domain.model

import java.util.UUID

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class VideoQuality(val label: String, val heightPx: Int, val approxMbPerMin: Double) {
    P480("480p", 480, 6.5),
    P720("720p", 720, 12.0),
    P1080("1080p", 1080, 22.0)
}

enum class AudioQuality(val label: String, val kbps: Int, val approxMbPerMin: Double) {
    KBPS_128("128 kbps", 128, 0.96),
    KBPS_192("192 kbps", 192, 1.44),
    KBPS_320("320 kbps", 320, 2.40)
}

enum class NetworkRule(val label: String, val description: String) {
    WIFI_ONLY("Wi-Fi Only", "Download only when connected to Wi-Fi"),
    WIFI_AND_CELLULAR("Wi-Fi & Cellular Data", "Allow downloads over mobile data")
}

enum class Platform(
    val displayName: String,
    val shortCode: String,
    val hosts: List<String>,
    val supportsAudioExtract: Boolean = true,
    val accentColorHex: Long
) {
    YOUTUBE("YouTube", "YT", listOf("youtube.com", "youtu.be", "music.youtube.com"), true, 0xFFFF4B4B),
    INSTAGRAM("Instagram", "IG", listOf("instagram.com", "instagr.am"), true, 0xFFE1306C),
    FACEBOOK("Facebook", "FB", listOf("facebook.com", "fb.watch", "fb.com"), true, 0xFF3B82F6),
    X("X", "X", listOf("x.com", "twitter.com", "t.co"), true, 0xFF94A3B8),
    THREADS("Threads", "TH", listOf("threads.net", "threads.com"), true, 0xFFCBD5E1),
    PINTEREST("Pinterest", "PIN", listOf("pinterest.com", "pin.it"), false, 0xFFE60023),
    TIKTOK("TikTok", "TT", listOf("tiktok.com", "vm.tiktok.com", "vt.tiktok.com"), true, 0xFF2DD4BF),
    SNACKVIDEO("SnackVideo", "SV", listOf("snackvideo.com", "sck.io"), true, 0xFFF59E0B),
    REDDIT("Reddit", "RD", listOf("reddit.com", "redd.it", "v.redd.it"), true, 0xFFFF6B35),
    UNKNOWN("Web", "URL", emptyList(), true, 0xFF60A5FA)
}

enum class MediaFormat(val label: String, val extension: String, val mimeType: String) {
    MP4("MP4 Video", "mp4", "video/mp4"),
    MP3("MP3 Audio", "mp3", "audio/mpeg"),
    IMAGE("Image", "jpg", "image/jpeg")
}

enum class DownloadStatus {
    QUEUED,
    ACTIVE,
    PAUSED,
    WAITING_FOR_WIFI,
    COMPLETED,
    FAILED
}

enum class CliLogLevel(val tag: String) {
    INFO("INFO"),
    OK("OK"),
    WARN("WARN"),
    ERROR("ERR"),
    CMD("CMD"),
    PROGRESS("PROG")
}

enum class NotificationType {
    COMPLETED,
    PAUSED,
    WIFI_HOLD,
    ERROR,
    INFO
}

enum class CreatorLabelType(val label: String) {
    ARTIST("Artist"),
    UPLOADER("Uploader")
}

data class CreatorInfo(
    val name: String,
    val labelType: CreatorLabelType
)

data class MediaItem(
    val id: String = UUID.randomUUID().toString(),
    val sourceUrl: String,
    val platform: Platform,
    val title: String,
    val creator: CreatorInfo,
    val durationSeconds: Int, // 0 for static image posts
    val isMusicDetected: Boolean,
    val isImageOnly: Boolean,
    val availableAudio320: Boolean = false,
    val estimatedVideoSizeMb: Double,
    val estimatedAudioSizeMb: Double,
    val estimatedImageSizeMb: Double = 2.4,
    val selectedFormat: MediaFormat = if (isImageOnly) MediaFormat.IMAGE else MediaFormat.MP4,
    val thumbnailSeed: Int = 0,
    val thumbnailSubtitle: String = platform.displayName,
    val metadataCategory: String? = null
) {
    val activeEstimatedSizeMb: Double
        get() = when (selectedFormat) {
            MediaFormat.MP4 -> estimatedVideoSizeMb
            MediaFormat.MP3 -> estimatedAudioSizeMb
            MediaFormat.IMAGE -> estimatedImageSizeMb
        }

    val formattedDuration: String
        get() {
            if (isImageOnly || durationSeconds <= 0) return "Photo"
            val hours = durationSeconds / 3600
            val minutes = (durationSeconds % 3600) / 60
            val seconds = durationSeconds % 60
            return if (isMusicDetected && hours == 0) {
                "♪ $minutes.${seconds.toString().padStart(2, '0')}"
            } else if (hours > 0) {
                "%02d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }
}

data class CliLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val level: CliLogLevel,
    val message: String,
    val taskId: String? = null
)

data class DownloadTask(
    val id: String = UUID.randomUUID().toString(),
    val mediaItem: MediaItem,
    val format: MediaFormat,
    val requestedQualityLabel: String,
    val resolvedQualityLabel: String,
    val fallbackApplied: Boolean = false,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = 0f, // 0f..1f
    val downloadedMb: Double = 0.0,
    val totalMb: Double = mediaItem.activeEstimatedSizeMb,
    val speedMbps: Double = 0.0,
    val etaSeconds: Int = 0,
    val outputUri: String? = null,
    val failureReason: String? = null,
    val failureSuggestion: String? = null,
    val cliLogs: List<CliLogEntry> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val allowCellularOverride: Boolean = false
)

data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val type: NotificationType,
    val title: String,
    val message: String,
    val timestampLabel: String,
    val isRead: Boolean = false,
    val relatedTaskId: String? = null
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultVideoQuality: VideoQuality = VideoQuality.P720,
    val defaultAudioQuality: AudioQuality = AudioQuality.KBPS_192,
    val networkRule: NetworkRule = NetworkRule.WIFI_ONLY,
    val advancedOptionSyncedOpen: Boolean = false
)

sealed interface UrlValidationResult {
    data class Valid(
        val normalizedUrl: String,
        val platform: Platform
    ) : UrlValidationResult

    data class Invalid(val reason: String) : UrlValidationResult
}
