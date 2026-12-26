package com.example

import android.app.Application
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.data.repository.NewPipeRepository
import com.example.data.repository.YtMusicRepository
import com.example.engine.DirectMediaDownloader
import com.example.engine.NewPipeDownloader
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class MyApp : Application() {

    lateinit var downloader: DirectMediaDownloader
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

        // NewPipeExtractor init (fast stream extraction, related songs, and search)
        try {
            NewPipe.init(
                NewPipeDownloader(this),
                Localization("en", "IN"),
                ContentCountry("IN")
            )
        } catch (t: Throwable) {
            Log.e("MyApp", "NewPipe init failed", t)
        }

        downloader = DirectMediaDownloader(this)
        newPipeRepository = NewPipeRepository()
        ytMusicRepository = YtMusicRepository(this)
        database = AppDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        mediaRepository = MediaRepository(
            appContext = this,
            database = database,
            downloader = downloader,
            newPipeRepository = newPipeRepository,
            preferencesRepository = preferencesRepository
        )
    }

    override fun onTerminate() {
        if (::ytMusicRepository.isInitialized) {
            ytMusicRepository.close()
        }
        super.onTerminate()
    }
}
