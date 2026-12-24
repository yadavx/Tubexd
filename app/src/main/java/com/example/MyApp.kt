package com.example

import android.app.Application
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.data.repository.NewPipeRepository
import com.example.data.repository.YtMusicRepository
import com.example.engine.NewPipeDownloader
import com.example.engine.YtDlpEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class MyApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var ytDlpEngine: YtDlpEngine
        private set
    lateinit var newPipeRepository: NewPipeRepository
        private set
    lateinit var ytMusicRepository: YtMusicRepository
        private set
    lateinit var database: AppDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var mediaRepository: MediaRepository
        private set

    override fun onCreate() {
        super.onCreate()

        // NewPipeExtractor init (Home shelves & fast Search)
        try {
            NewPipe.init(
                NewPipeDownloader(),
                Localization("en", "IN"),
                ContentCountry("IN")
            )
        } catch (t: Throwable) {
            Log.e("MyApp", "NewPipe init failed", t)
        }

        ytDlpEngine = YtDlpEngine(this)
        newPipeRepository = NewPipeRepository()
        ytMusicRepository = YtMusicRepository()
        database = AppDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        mediaRepository = MediaRepository(
            database = database,
            engine = ytDlpEngine,
            newPipeRepository = newPipeRepository,
            preferencesRepository = preferencesRepository
        )

        // YoutubeDL & FFmpeg init (Stream URL & Download) off the main thread
        appScope.launch {
            mediaRepository.initEngine()
        }
    }

    override fun onTerminate() {
        if (::ytMusicRepository.isInitialized) {
            ytMusicRepository.close()
        }
        super.onTerminate()
    }
}
