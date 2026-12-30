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

    @Query("UPDATE downloads SET thumbnailUrl = :thumbnailUrl WHERE processId = :processId")
    suspend fun updateThumbnail(processId: String, thumbnailUrl: String)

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

@Database(
    entities = [
        DownloadEntity::class,
        HistoryEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun historyDao(): HistoryDao

    companion object {
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                // Intermediate schema superseded by v4 cleanup migration
            }
        }

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `similar_artists`")
                db.execSQL("DROP TABLE IF EXISTS `quick_picks`")
            }
        }

        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                // Superseded by MIGRATION_5_6
            }
        }

        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `home_shelf_items`")
                db.execSQL("DROP TABLE IF EXISTS `home_shelves`")
                db.execSQL("DROP TABLE IF EXISTS `play_history`")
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
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
