package com.example.dl_all

import com.example.dl_all.domain.model.CreatorLabelType
import com.example.dl_all.domain.model.Platform
import com.example.dl_all.domain.model.UrlValidationResult
import com.example.dl_all.domain.parser.UrlValidatorAndParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorAndParserTest {

    @Test
    fun validatesSupportedSocialUrls() {
        val yt = UrlValidatorAndParser.validate("https://youtu.be/abc123")
        assertTrue(yt is UrlValidationResult.Valid)
        assertEquals(Platform.YOUTUBE, (yt as UrlValidationResult.Valid).platform)

        val tt = UrlValidatorAndParser.validate("https://www.tiktok.com/@creator/video/9988")
        assertTrue(tt is UrlValidationResult.Valid)
        assertEquals(Platform.TIKTOK, (tt as UrlValidationResult.Valid).platform)

        val pin = UrlValidatorAndParser.validate("https://pin.it/4xYz99")
        assertTrue(pin is UrlValidationResult.Valid)
        assertEquals(Platform.PINTEREST, (pin as UrlValidationResult.Valid).platform)
    }

    @Test
    fun rejectsSpotifyAndDrmLinks() {
        val spotify = UrlValidatorAndParser.validate("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC")
        assertTrue(spotify is UrlValidationResult.Invalid)
        assertTrue((spotify as UrlValidationResult.Invalid).reason.contains("DRM", ignoreCase = true))
    }

    @Test
    fun rejectsEmptyMalformedAndHomepageUrls() {
        assertTrue(UrlValidatorAndParser.validate("") is UrlValidationResult.Invalid)
        assertTrue(UrlValidatorAndParser.validate("not a url") is UrlValidationResult.Invalid)
        assertTrue(UrlValidatorAndParser.validate("https://youtube.com") is UrlValidationResult.Invalid)
    }

    @Test
    fun extractsUrlFromSharedText() {
        val extracted = UrlValidatorAndParser.extractUrlFromSharedText(
            "Check this clip https://instagram.com/reel/C99abc123/ awesome!"
        )
        assertEquals("https://instagram.com/reel/C99abc123/", extracted)
    }

    @Test
    fun resolvesSmartCreatorLabelCorrectly() {
        val (ytMusicInfo, ytMusicDetected) = UrlValidatorAndParser.resolveCreatorInfo(
            platform = Platform.YOUTUBE,
            title = "Midnight Sky (Official MV)",
            uploaderName = "Nova - Topic",
            metadataCategory = "Music"
        )
        assertTrue(ytMusicDetected)
        assertEquals(CreatorLabelType.ARTIST, ytMusicInfo.labelType)
        assertEquals("Nova", ytMusicInfo.name)

        val (ttInfo, ttMusicDetected) = UrlValidatorAndParser.resolveCreatorInfo(
            platform = Platform.TIKTOK,
            title = "Official MV Dance Cover",
            uploaderName = "@dancer",
            metadataCategory = "Music"
        )
        assertFalse(ttMusicDetected)
        assertEquals(CreatorLabelType.UPLOADER, ttInfo.labelType)
        assertEquals("@dancer", ttInfo.name)
    }
}
