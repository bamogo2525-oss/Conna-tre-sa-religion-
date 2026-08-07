package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.Tradition
import com.example.data.model.Video
import com.example.data.model.UserPreference
import com.example.data.model.Post
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.model.SavedFilter
import com.example.data.model.VideoCollection
import com.example.data.model.WatchHistory
import com.example.data.model.OfflineVideo
import com.example.data.model.FavoriteVideo
import com.example.data.model.Comment
import com.example.data.model.StudioDraft
import com.example.data.model.SpiritualPracticeLog
import kotlinx.coroutines.flow.Flow

@Dao
interface SentiersDao {
    @Query("SELECT * FROM traditions")
    fun getAllTraditions(): Flow<List<Tradition>>

    @Query("SELECT * FROM posts ORDER BY timestamp DESC")
    fun getAllPosts(): Flow<List<Post>>

    @Query("SELECT * FROM groups")
    fun getAllGroups(): Flow<List<Group>>

    @Query("SELECT * FROM videos WHERE isShort = 0 ORDER BY timestamp DESC")
    fun getLatestVideos(): Flow<List<Video>>

    @Query("SELECT * FROM videos WHERE (traditionId = :traditionId OR category IN ('Evangelization', 'Debate')) AND isShort = 0 ORDER BY timestamp DESC")
    fun getFilteredVideos(traditionId: String): Flow<List<Video>>

    @Query("SELECT * FROM videos WHERE traditionId = :traditionId AND isShort = 0")
    fun getVideosByTradition(traditionId: String): Flow<List<Video>>

    @Query("SELECT * FROM videos WHERE isShort = 1")
    fun getShorts(): Flow<List<Video>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideos(videos: List<Video>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTraditions(traditions: List<Tradition>)

    @Query("SELECT * FROM user_preferences WHERE `key` = :key")
    suspend fun getPreference(key: String): UserPreference?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePreference(preference: UserPreference)

    @Query("DELETE FROM user_preferences WHERE `key` = :key")
    suspend fun deletePreference(key: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<Post>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: Post)

    @Query("UPDATE posts SET likesCount = likesCount + 1 WHERE id = :postId")
    suspend fun likePost(postId: String)

    @Query("UPDATE posts SET reportCount = reportCount + 1 WHERE id = :postId")
    suspend fun reportPost(postId: String)

    @Query("UPDATE posts SET isBlocked = 1 WHERE id = :postId")
    suspend fun blockPost(postId: String)

    @Query("DELETE FROM posts WHERE id = :postId")
    suspend fun deletePost(postId: String)

    @Query("UPDATE videos SET reportCount = reportCount + 1 WHERE id = :videoId")
    suspend fun reportVideo(videoId: String)

    @Query("UPDATE videos SET isBlocked = 1 WHERE id = :videoId")
    suspend fun blockVideo(videoId: String)

    @Query("DELETE FROM videos WHERE id = :videoId")
    suspend fun deleteVideo(videoId: String)

    @Query("UPDATE comments SET reportCount = reportCount + 1 WHERE id = :commentId")
    suspend fun reportComment(commentId: String)

    @Query("UPDATE comments SET isBlocked = 1 WHERE id = :commentId")
    suspend fun blockComment(commentId: String)

    @Query("DELETE FROM comments WHERE id = :commentId")
    suspend fun deleteComment(commentId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: Comment)

    @Query("SELECT * FROM comments WHERE videoId = :videoId ORDER BY timestamp DESC")
    fun getCommentsForVideo(videoId: String): Flow<List<Comment>>

    @Query("SELECT * FROM comments WHERE postId = :postId ORDER BY timestamp DESC")
    fun getCommentsForPost(postId: String): Flow<List<Comment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroups(groups: List<Group>)

    // Recent Filters
    @Query("SELECT * FROM recent_filters ORDER BY timestamp DESC LIMIT 10")
    fun getRecentFilters(): Flow<List<SavedFilter>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedFilter(filter: SavedFilter)

    @Query("DELETE FROM recent_filters WHERE id = :filterId")
    suspend fun deleteSavedFilter(filterId: Int)

    @Query("DELETE FROM recent_filters")
    suspend fun clearRecentFilters()

    // Video Collections
    @Query("SELECT * FROM video_collections ORDER BY timestamp DESC")
    fun getAllCollections(): Flow<List<VideoCollection>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: VideoCollection)

    @Query("DELETE FROM video_collections WHERE id = :id")
    suspend fun deleteCollection(id: String)

    // Watch History
    @Query("SELECT * FROM watch_history ORDER BY timestamp DESC")
    fun getWatchHistory(): Flow<List<WatchHistory>>

    @Query("SELECT * FROM watch_history WHERE videoId = :videoId")
    suspend fun getWatchHistoryForVideo(videoId: String): WatchHistory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchHistory(history: WatchHistory)

    @Query("DELETE FROM watch_history WHERE videoId = :videoId")
    suspend fun deleteWatchHistory(videoId: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearWatchHistory()

    // Offline Videos
    @Query("SELECT * FROM offline_videos ORDER BY timestamp DESC")
    fun getAllOfflineVideos(): Flow<List<OfflineVideo>>

    @Query("SELECT * FROM offline_videos WHERE videoId = :videoId")
    suspend fun getOfflineVideo(videoId: String): OfflineVideo?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOfflineVideo(offlineVideo: OfflineVideo)

    @Query("DELETE FROM offline_videos WHERE videoId = :videoId")
    suspend fun deleteOfflineVideo(videoId: String)

    // Favorite Videos
    @Query("SELECT * FROM favorite_videos ORDER BY timestamp DESC")
    fun getAllFavoriteVideos(): Flow<List<FavoriteVideo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteVideo(favorite: FavoriteVideo)

    @Query("DELETE FROM favorite_videos WHERE videoId = :videoId")
    suspend fun deleteFavoriteVideo(videoId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_videos WHERE videoId = :videoId LIMIT 1)")
    suspend fun isFavoriteVideo(videoId: String): Boolean

    // Studio Drafts
    @Query("SELECT * FROM studio_drafts ORDER BY lastModified DESC")
    fun getAllStudioDrafts(): Flow<List<StudioDraft>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudioDraft(draft: StudioDraft)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudioDrafts(drafts: List<StudioDraft>)

    @Query("DELETE FROM studio_drafts WHERE id = :draftId")
    suspend fun deleteStudioDraft(draftId: String)

    // Spiritual Practice Logs (Méditation / Lecture Spirituelle / Prière)
    @Query("SELECT * FROM spiritual_practice_logs ORDER BY timestamp DESC")
    fun getAllSpiritualPracticeLogs(): Flow<List<SpiritualPracticeLog>>

    @Query("SELECT * FROM spiritual_practice_logs WHERE dateString = :date ORDER BY timestamp DESC")
    fun getSpiritualPracticeLogsByDate(date: String): Flow<List<SpiritualPracticeLog>>

    @Query("SELECT SUM(durationMinutes) FROM spiritual_practice_logs WHERE dateString = :date")
    fun getTotalPracticeMinutesByDate(date: String): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpiritualPracticeLog(log: SpiritualPracticeLog)

    @Query("DELETE FROM spiritual_practice_logs WHERE id = :logId")
    suspend fun deleteSpiritualPracticeLog(logId: String)
}
