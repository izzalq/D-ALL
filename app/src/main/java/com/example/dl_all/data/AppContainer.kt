package com.example.dl_all.data

import android.content.Context
import com.example.dl_all.data.engine.MockMediaEngine
import com.example.dl_all.data.preferences.PreferencesRepository
import com.example.dl_all.data.repository.DownloadRepository
import com.example.dl_all.data.storage.MediaStoreWriter
import com.example.dl_all.domain.engine.MediaConverter
import com.example.dl_all.domain.engine.MediaExtractor

/**
 * Lightweight manual DI container keeping APK size minimal and startup fast.
 * To plug in real yt-dlp / FFmpeg wrappers, replace [defaultEngine] here.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val defaultEngine = MockMediaEngine()

    val mediaExtractor: MediaExtractor = defaultEngine
    val mediaConverter: MediaConverter = defaultEngine

    val preferencesRepository: PreferencesRepository = PreferencesRepository(appContext)
    val mediaStoreWriter: MediaStoreWriter = MediaStoreWriter(appContext)
    val downloadRepository: DownloadRepository = DownloadRepository(
        context = appContext,
        extractor = mediaExtractor,
        converter = mediaConverter
    )
}
