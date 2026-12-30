package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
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

@Entity(tableName = "home_shelves")
data class HomeShelfEntity(
    @PrimaryKey val shelfKey: String,
    val title: String,
    val sortOrder: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "home_shelf_items",
    primaryKeys = ["shelfKey", "videoId"],
    foreignKeys = [
        ForeignKey(
            entity = HomeShelfEntity::class,
            parentColumns = ["shelfKey"],
            childColumns = ["shelfKey"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("shelfKey")]
)
data class HomeShelfItemEntity(
    val shelfKey: String,
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val position: Int
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val playCount: Int = 1,
    val lastPlayedAt: Long = System.currentTimeMillis()
)

@Dao
interface HomeDao {
    @Query("SELECT * FROM home_shelves ORDER BY sortOrder ASC")
    fun observeShelves(): Flow<List<HomeShelfEntity>>

    @Query("SELECT * FROM home_shelf_items WHERE shelfKey = :shelfKey ORDER BY position ASC")
    fun observeItemsForShelf(shelfKey: String): Flow<List<HomeShelfItemEntity>>

    @Query("SELECT * FROM play_history ORDER BY lastPlayedAt DESC LIMIT 20")
    fun observeRecentPlays(): Flow<List<PlayHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShelves(shelves: List<HomeShelfEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShelfItems(items: List<HomeShelfItemEntity>)

    @Query("DELETE FROM home_shelf_items WHERE shelfKey = :shelfKey")
    suspend fun clearShelfItems(shelfKey: String)

    @Transaction
    suspend fun replaceShelf(
        shelf: HomeShelfEntity,
        items: List<HomeShelfItemEntity>
    ) {
        upsertShelves(listOf(shelf))
        clearShelfItems(shelf.shelfKey)
        upsertShelfItems(items)
    }

    @Query("SELECT * FROM play_history WHERE videoId = :videoId LIMIT 1")
    suspend fun getHistory(videoId: String): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: PlayHistoryEntity)
}

@Database(
    entities = [
        DownloadEntity::class,
        HistoryEntity::class,
        HomeShelfEntity::class,
        HomeShelfItemEntity::class,
        PlayHistoryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun historyDao(): HistoryDao
    abstract fun homeDao(): HomeDao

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
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `home_shelves` (`shelfKey` TEXT NOT NULL, `title` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`shelfKey`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `home_shelf_items` (`shelfKey` TEXT NOT NULL, `videoId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`shelfKey`, `videoId`), FOREIGN KEY(`shelfKey`) REFERENCES `home_shelves`(`shelfKey`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_home_shelf_items_shelfKey` ON `home_shelf_items` (`shelfKey`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `play_history` (`videoId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `thumbnailUrl` TEXT NOT NULL, `playCount` INTEGER NOT NULL, `lastPlayedAt` INTEGER NOT NULL, PRIMARY KEY(`videoId`))"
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
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
