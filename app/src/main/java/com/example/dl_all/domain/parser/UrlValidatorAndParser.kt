package com.example.dl_all.domain.parser

import com.example.dl_all.domain.model.CreatorInfo
import com.example.dl_all.domain.model.CreatorLabelType
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.domain.model.UrlValidationResult
import java.net.URI
import java.util.Locale

object UrlValidatorAndParser {

    private val drmBlockedHosts = listOf(
        "open.spotify.com",
        "spotify.com",
        "spotify.link",
        "music.apple.com",
        "netflix.com",
        "disneyplus.com",
        "primevideo.com",
        "tidal.com"
    )

    private val youtubeMusicKeywords = listOf(
        "official video",
        "official audio",
        "official mv",
        "official music video",
        "lyric video",
        "lyrics",
        "mv",
        "music video",
        "visualizer",
        "acoustic",
        "live session",
        "ost",
        "prod.",
        "topic"
    )

    private val urlRegex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)

    /**
     * Extracts the first URL candidate from shared text (e.g., "Check this out https://...").
     */
    fun extractUrlFromSharedText(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val match = urlRegex.find(rawText.trim())
        return match?.value?.trimEnd('.', ',', ';', ')', ']')
    }

    /**
     * Strictly validates a URL before triggering extraction.
     * Explicitly rejects DRM-protected platforms (such as Spotify).
     */
    fun validate(rawInput: String): UrlValidationResult {
        val candidate = extractUrlFromSharedText(rawInput) ?: rawInput.trim()
        if (candidate.isBlank()) {
            return UrlValidationResult.Invalid("Paste a public media link first.")
        }

        val withScheme = if (candidate.startsWith("http://", ignoreCase = true) ||
            candidate.startsWith("https://", ignoreCase = true)
        ) {
            candidate
        } else if (candidate.contains(".") && !candidate.contains(" ")) {
            "https://$candidate"
        } else {
            return UrlValidationResult.Invalid("Invalid URL format. Include a valid domain (e.g., https://youtu.be/...).")
        }

        val uri = runCatching { URI(withScheme) }.getOrNull()
            ?: return UrlValidationResult.Invalid("Malformed link. Please check the URL and try again.")

        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") {
            return UrlValidationResult.Invalid("Only http and https links are supported.")
        }

        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.")
            ?: return UrlValidationResult.Invalid("Link is missing a valid host domain.")

        if (!host.contains(".") || host.endsWith(".")) {
            return UrlValidationResult.Invalid("Domain name looks incomplete.")
        }

        if (drmBlockedHosts.any { host == it || host.endsWith(".$it") }) {
            return UrlValidationResult.Invalid(
                "DRM-protected services (like Spotify or Apple Music) are not supported. Use a public social link instead."
            )
        }

        val platform = detectPlatform(host)
        if (platform == Platform.UNKNOWN) {
            return UrlValidationResult.Invalid(
                "Unsupported platform ($host). Supported: YouTube, Instagram, Facebook, X, Threads, Pinterest, TikTok, SnackVideo, Reddit."
            )
        }

        val hasContentPath = !uri.path.isNullOrBlank() && uri.path != "/"
        val hasQuery = !uri.query.isNullOrBlank()
        if (!hasContentPath && !hasQuery) {
            return UrlValidationResult.Invalid(
                "This looks like the ${platform.displayName} homepage. Paste a link to a specific video, audio, or post."
            )
        }

        return UrlValidationResult.Valid(
            normalizedUrl = withScheme,
            platform = platform
        )
    }

    fun detectPlatform(host: String): Platform {
        val cleanHost = host.lowercase(Locale.ROOT).removePrefix("www.").removePrefix("m.")
        return Platform.entries.firstOrNull { platform ->
            platform != Platform.UNKNOWN && platform.hosts.any { domain ->
                cleanHost == domain || cleanHost.endsWith(".$domain")
            }
        } ?: Platform.UNKNOWN
    }

    /**
     * Smart Creator Label rule:
     * - If source is YouTube AND metadata category is Music or title contains music indicators
     *   (MV, Official Video, Official Audio, etc.), label the creator as "Artist".
     * - Otherwise (or for IG, TT, Pin, X, FB, Threads, SnackVideo, Reddit), fall back to "Uploader".
     */
    fun resolveCreatorInfo(
        platform: Platform,
        title: String,
        uploaderName: String,
        metadataCategory: String?
    ): Pair<CreatorInfo, Boolean> {
        val isYouTube = platform == Platform.YOUTUBE
        val loweredTitle = title.lowercase(Locale.ROOT)
        val loweredCategory = metadataCategory?.lowercase(Locale.ROOT).orEmpty()

        val matchesMusicCategory = loweredCategory == "music" || loweredCategory.contains("music")
        val matchesMusicKeyword = youtubeMusicKeywords.any { keyword ->
            when (keyword) {
                "mv", "ost" -> Regex("""\b$keyword\b""", RegexOption.IGNORE_CASE).containsMatchIn(loweredTitle)
                else -> loweredTitle.contains(keyword)
            }
        }
        val matchesYouTubeMusicHost = uploaderName.endsWith(" - Topic", ignoreCase = true)

        val isMusicOnYouTube = isYouTube && (matchesMusicCategory || matchesMusicKeyword || matchesYouTubeMusicHost)
        val displayCreatorName = if (matchesYouTubeMusicHost) {
            uploaderName.removeSuffix(" - Topic").trim()
        } else {
            uploaderName.ifBlank { "${platform.displayName} Creator" }
        }

        val info = CreatorInfo(
            name = displayCreatorName,
            labelType = if (isMusicOnYouTube) CreatorLabelType.ARTIST else CreatorLabelType.UPLOADER
        )
        return info to isMusicOnYouTube
    }
}
