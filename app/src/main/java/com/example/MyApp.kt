package com.example

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.MediaRepository
import com.example.data.repository.NewPipeRepository
import com.example.data.repository.PersonalizedLocalRepository
import com.example.data.repository.YtMusicRepository
import com.example.engine.DirectMediaDownloader
import com.example.engine.NewPipeDownloader
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class MyApp : Application(), ImageLoaderFactory {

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
    lateinit var personalizedRepository: PersonalizedLocalRepository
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
        personalizedRepository = PersonalizedLocalRepository(
            dao = database.personalizedDiscoveryDao(),
            remote = ytMusicRepository
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(128L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(160)
            .build()
    }

    override fun onTerminate() {
        if (::ytMusicRepository.isInitialized) {
            ytMusicRepository.close()
        }
        super.onTerminate()
    }
}
