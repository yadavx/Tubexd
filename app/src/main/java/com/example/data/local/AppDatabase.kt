package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.DownloadStatus
import com.example.data.model.FormatType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val processId: String,
    val videoUrl: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String?,
    val filePath: String?,
    val formatType: String = FormatType.VIDEO_MP4.name,
    val qualityLabel: String,
    val durationSec: Long,
    val fileSizeBytes: Long = 0L,
    val progressPercent: Float = 0f,
    val etaSeconds: Long = -1L,
    val speedLabel: String = "",
    val totalSizeLabel: String = "",
    val statusLine: String = "Queued",
    val status: String = DownloadStatus.QUEUED.name,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val videoUrl: String,
    val videoId: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String?,
    val durationSec: Long,
    val viewCount: Long = 0L,
    val description: String = "",
    val lastPositionMs: Long = 0L,
    val isBookmarked: Boolean = false,
    val watchedAt: Long = System.currentTimeMillis()
)

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status IN ('QUEUED', 'DOWNLOADING', 'PROCESSING') ORDER BY createdAt DESC")
    fun observeActive(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY completedAt DESC, createdAt DESC")
    fun observeCompleted(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadEntity)

    @Query(
        "UPDATE downloads SET progressPercent = :progress, etaSeconds = :eta, speedLabel = :speedLabel, totalSizeLabel = :totalSizeLabel, statusLine = :line, status = :status WHERE processId = :processId"
    )
    suspend fun updateProgress(
        processId: String,
        progress: Float,
        eta: Long,
        speedLabel: String,
        totalSizeLabel: String,
        line: String,
        status: String
    )

    @Query(
        "UPDATE downloads SET status = :status, filePath = :filePath, fileSizeBytes = :fileSizeBytes, progressPercent = 100, etaSeconds = 0, statusLine = 'Saved to device', completedAt = :completedAt, errorMessage = NULL WHERE processId = :processId"
    )
    suspend fun markCompleted(
        processId: String,
        status: String = DownloadStatus.COMPLETED.name,
        filePath: String?,
        fileSizeBytes: Long,
        completedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE downloads SET status = :status, errorMessage = :errorMessage, statusLine = :statusLine WHERE processId = :processId"
    )
    suspend fun markEnded(
        processId: String,
        status: String,
        errorMessage: String?,
        statusLine: String
    )

    @Query("DELETE FROM downloads WHERE processId = :processId")
    suspend fun deleteById(processId: String)

    @Query("SELECT * FROM downloads WHERE processId = :processId LIMIT 1")
    suspend fun getById(processId: String): DownloadEntity?
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY watchedAt DESC LIMIT 60")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE isBookmarked = 1 ORDER BY watchedAt DESC")
    fun observeBookmarks(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE videoUrl = :url LIMIT 1")
    suspend fun getByUrl(url: String): HistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HistoryEntity)

    @Query("UPDATE history SET isBookmarked = :bookmarked WHERE videoUrl = :url")
    suspend fun setBookmarked(url: String, bookmarked: Boolean)

    @Query("UPDATE history SET lastPositionMs = :positionMs WHERE videoUrl = :url")
    suspend fun updatePosition(url: String, positionMs: Long)

    @Query("DELETE FROM history WHERE videoUrl = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM history WHERE isBookmarked = 0")
    suspend fun clearUnbookmarkedHistory()
}

@Entity(tableName = "similar_artists")
data class SimilarArtistEntity(
    @PrimaryKey val browseId: String,
    val seedArtistId: String,
    val seedArtistName: String,
    val name: String,
    val subscribersText: String?,
    val thumbnailUrl: String,
    val position: Int = 0,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quick_picks")
data class QuickPickEntity(
    @PrimaryKey val videoId: String,
    val seedVideoId: String,
    val seedTitle: String = "",
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val position: Int = 0,
    val cachedAt: Long = System.currentTimeMillis()
)

@Dao
interface PersonalizedDiscoveryDao {
    @Query("SELECT * FROM similar_artists ORDER BY position ASC, cachedAt DESC")
    fun observeSimilarArtists(): Flow<List<SimilarArtistEntity>>

    @Query("SELECT * FROM quick_picks ORDER BY position ASC, cachedAt DESC")
    fun observeQuickPicks(): Flow<List<QuickPickEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSimilarArtists(items: List<SimilarArtistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuickPicks(items: List<QuickPickEntity>)

    @Query("DELETE FROM similar_artists")
    suspend fun clearSimilarArtists()

    @Query("DELETE FROM quick_picks")
    suspend fun clearQuickPicks()

    @androidx.room.Transaction
    suspend fun replaceSimilarArtists(items: List<SimilarArtistEntity>) {
        clearSimilarArtists()
        if (items.isNotEmpty()) insertSimilarArtists(items)
    }

    @androidx.room.Transaction
    suspend fun replaceQuickPicks(items: List<QuickPickEntity>) {
        clearQuickPicks()
        if (items.isNotEmpty()) insertQuickPicks(items)
    }

    @androidx.room.Transaction
    suspend fun clearAll() {
        clearSimilarArtists()
        clearQuickPicks()
    }
}

@Database(
    entities = [
        DownloadEntity::class,
        HistoryEntity::class,
        SimilarArtistEntity::class,
        QuickPickEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun historyDao(): HistoryDao
    abstract fun personalizedDiscoveryDao(): PersonalizedDiscoveryDao

    companion object {
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `similar_artists` (
                        `browseId` TEXT NOT NULL,
                        `seedArtistId` TEXT NOT NULL,
                        `seedArtistName` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `subscribersText` TEXT,
                        `thumbnailUrl` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        `cachedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`browseId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quick_picks` (
                        `videoId` TEXT NOT NULL,
                        `seedVideoId` TEXT NOT NULL,
                        `seedTitle` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `thumbnailUrl` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        `cachedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`videoId`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "streamvault.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
