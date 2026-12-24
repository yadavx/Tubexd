package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.engine.YtDlpEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var ytDlpEngine: YtDlpEngine
        private set
    lateinit var database: AppDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var mediaRepository: MediaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        ytDlpEngine = YtDlpEngine(this)
        database = AppDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        mediaRepository = MediaRepository(
            database = database,
            engine = ytDlpEngine,
            preferencesRepository = preferencesRepository
        )
        // Initialize YoutubeDL & FFmpeg off the main thread to keep cold start snappy
        appScope.launch {
            mediaRepository.initEngine()
        }
    }
}
