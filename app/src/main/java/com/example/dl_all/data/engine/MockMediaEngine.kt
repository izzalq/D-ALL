package com.example.dl_all.data.engine

import com.example.dl_all.domain.engine.ConversionProgress
import com.example.dl_all.domain.engine.ConversionRequest
import com.example.dl_all.domain.engine.ExtractionResult
import com.example.dl_all.domain.engine.MediaConverter
import com.example.dl_all.domain.engine.MediaEngineException
import com.example.dl_all.domain.engine.MediaExtractor
import com.example.dl_all.domain.engine.ResolvedFormatSpec
import com.example.dl_all.domain.model.AudioQuality
import com.example.dl_all.domain.model.CliLogEntry
import com.example.dl_all.domain.model.CliLogLevel
import com.example.dl_all.domain.model.MediaFormat
import com.example.dl_all.domain.model.MediaItem
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.domain.model.VideoQuality
import com.example.dl_all.domain.parser.UrlValidatorAndParser
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Default resilient mock implementation of [MediaExtractor] and [MediaConverter].
 * Swap this out inside [com.example.dl_all.data.AppContainer] with a real yt-dlp / FFmpeg wrapper
 * without changing any UI, ViewModel, or Worker code.
 *
 * URL hints for testing flows:
 * - Single item: any normal YouTube/IG/TikTok/X/FB/Threads/Pinterest/SnackVideo/Reddit link
 * - Multiple items: URL containing `playlist`, `list=`, `carousel`, `slide`, `album`, `multi`, or `gallery`
 * - Errors: URL containing `private`, `404`/`deleted`, `fail`, or `nostorage`
 */
class MockMediaEngine : MediaExtractor, MediaConverter {

    private fun nowTag(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    private fun log(level: CliLogLevel, message: String, taskId: String? = null) = CliLogEntry(
        timestamp = nowTag(),
        level = level,
        message = message,
        taskId = taskId
    )

    override suspend fun extractMetadata(
        url: String,
        platform: Platform,
        defaultVideoQuality: VideoQuality,
        defaultAudioQuality: AudioQuality,
        onLog: (CliLogEntry) -> Unit
    ): Result<ExtractionResult> = runCatching {
        val lowered = url.lowercase(Locale.ROOT)
        val isMultiItem = isCollectionUrl(platform, lowered)
        val modeFlag = if (isMultiItem) "--yes-playlist" else "--no-playlist"

        onLog(log(CliLogLevel.CMD, "dl-all-extractor --dump-json $modeFlag \"$url\""))
        delay(220)
        onLog(log(CliLogLevel.INFO, "[${platform.displayName.lowercase(Locale.ROOT)}] Resolving URL handshake..."))
        delay(260)

        when {
            lowered.contains("private") -> {
                onLog(log(CliLogLevel.ERROR, "[${platform.shortCode}] HTTP 403 Forbidden: media is private or login-gated"))
                throw MediaEngineException(
                    humanReadableReason = "This post is private or requires an account login.",
                    suggestion = "Make sure the link points to a public post that can be viewed without signing in.",
                    errorCode = "ERR_PRIVATE_POST"
                )
            }

            lowered.contains("404") || lowered.contains("deleted") -> {
                onLog(log(CliLogLevel.ERROR, "[${platform.shortCode}] HTTP 404 Not Found: resource removed"))
                throw MediaEngineException(
                    humanReadableReason = "This link appears to be broken or the post was deleted.",
                    suggestion = "Verify the URL in the original app and try pasting it again.",
                    errorCode = "ERR_NOT_FOUND"
                )
            }
        }

        val seed = abs(url.hashCode())

        if (isMultiItem) {
            val isYouTubePlaylist = platform == Platform.YOUTUBE
            val collectionTitle = if (isYouTubePlaylist) {
                "Curated YouTube Playlist"
            } else {
                "${platform.displayName} Carousel Post"
            }
            val itemCount = 3 + (seed % 2) // 3 or 4 items for crisp batch preview
            val items = (1..itemCount).map { idx ->
                buildCollectionItem(
                    url = url,
                    platform = platform,
                    index = idx,
                    seed = seed + idx * 17,
                    isYouTubePlaylist = isYouTubePlaylist,
                    defaultVideoQuality = defaultVideoQuality,
                    defaultAudioQuality = defaultAudioQuality
                )
            }
            onLog(
                log(
                    CliLogLevel.OK,
                    "[detect] multi_item=true | count=${items.size} | collection=\"$collectionTitle\""
                )
            )
            ExtractionResult(
                sourceUrl = url,
                platform = platform,
                items = items,
                collectionTitle = collectionTitle
            )
        } else {
            val item = buildSingleItem(
                url = url,
                platform = platform,
                seed = seed,
                lowered = lowered,
                defaultVideoQuality = defaultVideoQuality,
                defaultAudioQuality = defaultAudioQuality
            )
            onLog(log(CliLogLevel.INFO, "[meta] title=\"${item.title}\" | ${item.creator.labelType.label}=\"${item.creator.name}\""))
            delay(180)
            onLog(
                log(
                    CliLogLevel.OK,
                    "[detect] multi_item=false | platform=${platform.displayName} | creator_label=${item.creator.labelType.label} | audio_320=${item.availableAudio320}"
                )
            )
            ExtractionResult(
                sourceUrl = url,
                platform = platform,
                items = listOf(item)
            )
        }
    }

    private fun isCollectionUrl(platform: Platform, loweredUrl: String): Boolean {
        if (platform == Platform.YOUTUBE) {
            return loweredUrl.contains("/playlist") || loweredUrl.contains("list=")
        }
        val multiKeywords = listOf("carousel", "slide", "album", "multi", "gallery", "playlist")
        return multiKeywords.any { loweredUrl.contains(it) }
    }

    private fun buildSingleItem(
        url: String,
        platform: Platform,
        seed: Int,
        lowered: String,
        defaultVideoQuality: VideoQuality,
        defaultAudioQuality: AudioQuality
    ): MediaItem {
        val isImageOnly = (platform == Platform.PINTEREST && !lowered.contains("video")) ||
            (platform == Platform.INSTAGRAM && lowered.contains("/p/") && !lowered.contains("reel") && seed % 2 == 0) ||
            (platform == Platform.THREADS && lowered.contains("photo"))

        val isMusicCandidate = platform == Platform.YOUTUBE && (
            lowered.contains("music") ||
                lowered.contains("mv") ||
                lowered.contains("audio") ||
                seed % 2 == 0
            )

        val (rawTitle, rawUploader, category, durationSec) = when (platform) {
            Platform.YOUTUBE -> {
                if (isMusicCandidate) {
                    Quad("Midnight Aurora (Official Audio)", "Nova Pulse - Topic", "Music", 134 + (seed % 110))
                } else {
                    Quad("Minimalist Desk Tour 2026 — Deep Blue Setup", "Kairo Studio", "Technology", 412 + (seed % 240))
                }
            }

            Platform.INSTAGRAM -> {
                if (isImageOnly) {
                    Quad("Blue Hour Architecture Study", "@lensbyarief", "Photo", 0)
                } else {
                    Quad("Street Coffee Pour Reel", "@brewandframes", "Reels", 29 + (seed % 45))
                }
            }

            Platform.TIKTOK -> Quad("60s Clean Motion Transition Tutorial", "@motioncraft", "Short", 42 + (seed % 50))
            Platform.PINTEREST -> Quad("Glassmorphic UI Moodboard Pin", "aurora_design", "Pin", 0)
            Platform.FACEBOOK -> Quad("Live Acoustic Harbor Session", "Coastal Notes", "Video", 185 + (seed % 120))
            Platform.X -> Quad("Space Launch Night Telemetry Clip", "@orbitalfeed", "Video", 64 + (seed % 90))
            Platform.THREADS -> Quad("Calm Morning Workspace Frame", "@dailyzen", "Post", if (isImageOnly) 0 else 28)
            Platform.SNACKVIDEO -> Quad("Quick Ramen Hack Under 30 Seconds", "@dapurcepat", "Short", 27 + (seed % 30))
            Platform.REDDIT -> Quad("Time-lapse Clouds Over Mount Bromo", "u/skywatcher_id", "Video", 51 + (seed % 65))
            Platform.UNKNOWN -> Quad("Detected Media Post", "Unknown Uploader", "Media", 60)
        }

        val (creatorInfo, isMusicDetected) = UrlValidatorAndParser.resolveCreatorInfo(
            platform = platform,
            title = rawTitle,
            uploaderName = rawUploader,
            metadataCategory = category
        )

        val minutes = (durationSec / 60.0).coerceAtLeast(0.5)
        val videoSize = (minutes * defaultVideoQuality.approxMbPerMin).coerceIn(3.2, 420.0)
        val audioSize = (minutes * defaultAudioQuality.approxMbPerMin).coerceIn(0.8, 35.0)
        val available320 = isMusicDetected || (seed % 3 == 0)

        return MediaItem(
            sourceUrl = url,
            platform = platform,
            title = rawTitle,
            creator = creatorInfo,
            durationSeconds = durationSec,
            isMusicDetected = isMusicDetected,
            isImageOnly = isImageOnly,
            availableAudio320 = available320,
            estimatedVideoSizeMb = roundOneDecimal(videoSize),
            estimatedAudioSizeMb = roundOneDecimal(audioSize),
            estimatedImageSizeMb = 2.4,
            selectedFormat = if (isImageOnly) MediaFormat.IMAGE else MediaFormat.MP4,
            thumbnailSeed = seed,
            thumbnailSubtitle = platform.displayName,
            metadataCategory = category
        )
    }

    private fun buildCollectionItem(
        url: String,
        platform: Platform,
        index: Int,
        seed: Int,
        isYouTubePlaylist: Boolean,
        defaultVideoQuality: VideoQuality,
        defaultAudioQuality: AudioQuality
    ): MediaItem {
        val isImage = !isYouTubePlaylist && (platform == Platform.PINTEREST || index % 2 == 1)
        val title = when {
            isYouTubePlaylist && index % 2 == 1 -> "Post $index • Echoes of Blue (Official MV)"
            isYouTubePlaylist -> "Post $index • Ambient Focus Session #$index"
            isImage -> "Post $index • Slide Photo Frame"
            else -> "Post $index • Slide Clip"
        }
        val uploader = when {
            isYouTubePlaylist && index % 2 == 1 -> "Lumen Waves - Topic"
            isYouTubePlaylist -> "Kairo Studio"
            else -> "@${platform.displayName.lowercase(Locale.ROOT)}_creator"
        }
        val category = when {
            isYouTubePlaylist && index % 2 == 1 -> "Music"
            isImage -> "Photo"
            else -> "Video"
        }
        val durationSec = if (isImage) 0 else if (isYouTubePlaylist) 145 + (index * 32) else 18 + (index * 9)

        val (creatorInfo, isMusicDetected) = UrlValidatorAndParser.resolveCreatorInfo(
            platform = platform,
            title = title,
            uploaderName = uploader,
            metadataCategory = category
        )

        val minutes = (durationSec / 60.0).coerceAtLeast(0.4)
        val videoSize = (minutes * defaultVideoQuality.approxMbPerMin).coerceIn(3.5, 180.0)
        val audioSize = (minutes * defaultAudioQuality.approxMbPerMin).coerceIn(0.8, 22.0)

        return MediaItem(
            sourceUrl = "$url#item=$index",
            platform = platform,
            title = title,
            creator = creatorInfo,
            durationSeconds = durationSec,
            isMusicDetected = isMusicDetected,
            isImageOnly = isImage,
            availableAudio320 = isMusicDetected,
            estimatedVideoSizeMb = roundOneDecimal(videoSize),
            estimatedAudioSizeMb = roundOneDecimal(audioSize),
            estimatedImageSizeMb = roundOneDecimal(1.8 + (index * 0.4)),
            selectedFormat = if (isImage) MediaFormat.IMAGE else MediaFormat.MP4,
            thumbnailSeed = seed,
            thumbnailSubtitle = platform.displayName,
            metadataCategory = category
        )
    }

    override fun resolveFormat(request: ConversionRequest): ResolvedFormatSpec {
        return when (request.format) {
            MediaFormat.MP4 -> {
                val minutes = (request.mediaItem.durationSeconds / 60.0).coerceAtLeast(0.5)
                val size = (minutes * request.requestedVideoQuality.approxMbPerMin).coerceIn(3.2, 420.0)
                ResolvedFormatSpec(
                    requestedLabel = request.requestedVideoQuality.label,
                    resolvedLabel = request.requestedVideoQuality.label,
                    fallbackApplied = false,
                    totalMb = roundOneDecimal(size)
                )
            }

            MediaFormat.MP3 -> {
                val requested = request.requestedAudioQuality
                val shouldFallback = requested == AudioQuality.KBPS_320 && !request.mediaItem.availableAudio320
                val resolved = if (shouldFallback) AudioQuality.KBPS_192 else requested
                val minutes = (request.mediaItem.durationSeconds / 60.0).coerceAtLeast(0.5)
                val size = (minutes * resolved.approxMbPerMin).coerceIn(0.8, 35.0)
                ResolvedFormatSpec(
                    requestedLabel = requested.label,
                    resolvedLabel = resolved.label,
                    fallbackApplied = shouldFallback,
                    totalMb = roundOneDecimal(size)
                )
            }

            MediaFormat.IMAGE -> ResolvedFormatSpec(
                requestedLabel = "Original",
                resolvedLabel = "Original",
                fallbackApplied = false,
                totalMb = request.mediaItem.estimatedImageSizeMb
            )
        }
    }

    override suspend fun downloadAndConvert(
        request: ConversionRequest,
        spec: ResolvedFormatSpec,
        isPaused: () -> Boolean,
        isCancelled: () -> Boolean,
        onProgress: suspend (ConversionProgress) -> Unit,
        onLog: (CliLogEntry) -> Unit
    ): Result<ByteArray> = runCatching {
        val url = request.mediaItem.sourceUrl.lowercase(Locale.ROOT)
        val cmdSummary = when (request.format) {
            MediaFormat.MP4 -> "yt-dlp -f bestvideo[height<=${request.requestedVideoQuality.heightPx}]+bestaudio/best --merge-output-format mp4"
            MediaFormat.MP3 -> "yt-dlp -x --audio-format mp3 --audio-quality ${spec.resolvedLabel.replace(" ", "")}"
            MediaFormat.IMAGE -> "dl-all-fetch --image-original"
        }
        onLog(log(CliLogLevel.CMD, "$cmdSummary \"${request.mediaItem.sourceUrl}\""))

        if (spec.fallbackApplied) {
            onLog(
                log(
                    CliLogLevel.WARN,
                    "[audio] ${spec.requestedLabel} stream unavailable from source -> auto-fallback to ${spec.resolvedLabel}"
                )
            )
        }

        val startPct = (request.startProgress.coerceIn(0f, 0.95f) * 100).roundToInt()
        val stepSize = 5
        var currentPct = startPct

        while (currentPct < 100) {
            if (isCancelled()) {
                onLog(log(CliLogLevel.WARN, "[worker] Download cancelled by user"))
                throw MediaEngineException(
                    humanReadableReason = "Download was cancelled.",
                    suggestion = "You can start this download again anytime.",
                    errorCode = "ERR_CANCELLED"
                )
            }
            if (isPaused()) {
                onLog(log(CliLogLevel.WARN, "[worker] Paused cleanly at $currentPct% (state saved for resume)"))
                return Result.failure(PausedSignalException(currentPct / 100f))
            }

            if (currentPct >= 55 && url.contains("fail")) {
                onLog(log(CliLogLevel.ERROR, "[net] SocketTimeoutException: connection reset by peer at $currentPct%"))
                throw MediaEngineException(
                    humanReadableReason = "The connection dropped while downloading the media stream.",
                    suggestion = "Check your internet connection and tap Resume/Retry to continue.",
                    errorCode = "ERR_NETWORK_DROP"
                )
            }
            if (currentPct >= 40 && url.contains("nostorage")) {
                onLog(log(CliLogLevel.ERROR, "[io] ENOSPC: No space left on device while writing temp segment"))
                throw MediaEngineException(
                    humanReadableReason = "Not enough storage space available to save this file.",
                    suggestion = "Free up some storage space in your device settings and retry.",
                    errorCode = "ERR_LOW_STORAGE"
                )
            }

            delay(180)
            currentPct = (currentPct + stepSize).coerceAtMost(100)
            val progress = currentPct / 100f
            val downloaded = roundOneDecimal(spec.totalMb * progress)
            val speed = roundOneDecimal(2.8 + ((currentPct % 7) * 0.45))
            val remainingMb = (spec.totalMb - downloaded).coerceAtLeast(0.0)
            val eta = if (speed > 0) (remainingMb / speed).roundToInt().coerceAtLeast(1) else 0

            val barFilled = currentPct / 10
            val bar = "#".repeat(barFilled) + "-".repeat(10 - barFilled)
            onLog(
                log(
                    CliLogLevel.PROGRESS,
                    "[$bar] ${currentPct.toString().padStart(3, ' ')}%  $downloaded/${spec.totalMb} MB  ${speed} MB/s  ETA ${eta}s"
                )
            )
            onProgress(
                ConversionProgress(
                    progress = progress,
                    downloadedMb = downloaded,
                    totalMb = spec.totalMb,
                    speedMbps = speed,
                    etaSeconds = eta
                )
            )
        }

        if (request.format == MediaFormat.MP3) {
            onLog(log(CliLogLevel.INFO, "[ffmpeg] Embedding ID3 tags (${request.mediaItem.creator.labelType.label}: ${request.mediaItem.creator.name})"))
            delay(140)
        }
        onLog(log(CliLogLevel.OK, "[mediastore] Committed to Download/DL-ALL/ (${spec.resolvedLabel})"))

        "DL-ALL placeholder artifact for ${request.mediaItem.title} (${request.format.label} - ${spec.resolvedLabel})".encodeToByteArray()
    }

    private fun roundOneDecimal(value: Double): Double =
        ((value * 10.0).roundToInt() / 10.0)

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}

class PausedSignalException(val progress: Float) : Exception("Paused by user at ${(progress * 100).toInt()}%")
