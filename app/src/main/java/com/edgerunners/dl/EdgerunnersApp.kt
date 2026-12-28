package com.edgerunners.dl

import android.app.Application
import com.edgerunners.dl.data.MediaExporter
import com.edgerunners.dl.data.QueueRepository
import com.edgerunners.dl.data.SettingsStore
import com.edgerunners.dl.data.YtDlpEngine
import kotlinx.coroutines.Dispatchers

class EdgerunnersApp : Application() {

    lateinit var settingsStore: SettingsStore
        private set

    lateinit var ytDlpEngine: YtDlpEngine
        private set

    lateinit var queueRepository: QueueRepository
        private set

    lateinit var mediaExporter: MediaExporter
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(this)
        ytDlpEngine = YtDlpEngine(this, Dispatchers.IO)
        queueRepository = QueueRepository()
        mediaExporter = MediaExporter(this)
    }
}
