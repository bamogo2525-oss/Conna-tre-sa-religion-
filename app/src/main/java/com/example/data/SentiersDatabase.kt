package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Tradition
import com.example.data.model.Video
import com.example.data.model.UserPreference
import com.example.data.model.SavedFilter
import com.example.data.model.User
import com.example.data.model.Post
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.model.VideoCollection
import com.example.data.model.WatchHistory
import com.example.data.model.OfflineVideo
import com.example.data.model.Comment
import com.example.data.model.FavoriteVideo
import com.example.data.model.StudioDraft
import com.example.data.model.SpiritualPracticeLog
import com.example.data.messaging.*
import com.example.data.local.MessagingConverters

@Database(
    entities = [
        Tradition::class,
        Video::class,
        UserPreference::class,
        Message::class,
        Conversation::class,
        User::class,
        StatusUpdate::class,
        Post::class,
        Group::class,
        GroupMember::class,
        SavedFilter::class,
        VideoCollection::class,
        WatchHistory::class,
        OfflineVideo::class,
        FavoriteVideo::class,
        Comment::class,
        StudioDraft::class,
        SpiritualPracticeLog::class
    ],
    version = 18,
    exportSchema = false
)
@TypeConverters(MessagingConverters::class)
abstract class SentiersDatabase : RoomDatabase() {
    abstract fun dao(): SentiersDao
    abstract fun messagingDao(): MessagingDao

    companion object {
        @Volatile
        private var INSTANCE: SentiersDatabase? = null

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `offline_videos` (
                        `videoId` TEXT NOT NULL, 
                        `title` TEXT NOT NULL, 
                        `author` TEXT NOT NULL, 
                        `duration` TEXT NOT NULL, 
                        `thumbnail` TEXT NOT NULL, 
                        `videoUrl` TEXT NOT NULL, 
                        `filePath` TEXT NOT NULL, 
                        `sizeBytes` INTEGER NOT NULL, 
                        `progress` INTEGER NOT NULL, 
                        `status` TEXT NOT NULL, 
                        `timestamp` INTEGER NOT NULL, 
                        PRIMARY KEY(`videoId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_videos` (
                        `videoId` TEXT NOT NULL, 
                        `timestamp` INTEGER NOT NULL, 
                        PRIMARY KEY(`videoId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): SentiersDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SentiersDatabase::class.java,
                    "sentiers_database_v11"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
