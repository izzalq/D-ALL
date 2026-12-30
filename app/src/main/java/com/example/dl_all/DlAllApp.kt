package com.example.dl_all

import android.app.Application
import com.example.dl_all.data.AppContainer
import com.example.dl_all.data.worker.DownloadWorker

class DlAllApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DownloadWorker.ensureNotificationChannel(this)
    }
}
