package com.example.data

import com.example.data.model.Group
import com.example.data.model.Post
import com.example.data.model.Tradition
import com.example.data.model.UserPreference
import com.example.data.model.Video
import com.example.data.model.SavedFilter
import com.example.data.model.VideoCollection
import com.example.data.model.WatchHistory
import com.example.data.model.OfflineVideo
import com.example.data.model.FavoriteVideo
import com.example.data.model.Comment
import com.example.data.model.StudioDraft
import com.example.data.model.SpiritualPracticeLog
import kotlinx.coroutines.flow.Flow

/**
 * Interface Repository d'abstraction isolant l'UI des sources de données (Room, Cloud, API).
 */
interface SentiersRepository {
    val allTraditions: Flow<List<Tradition>>
    val latestVideos: Flow<List<Video>>
    val shorts: Flow<List<Video>>
    val allPosts: Flow<List<Post>>
    val allGroups: Flow<List<Group>>

    fun getFilteredVideos(traditionId: String): Flow<List<Video>>
    fun getVideosByTradition(traditionId: String): Flow<List<Video>>

    suspend fun insertVideos(videos: List<Video>)
    suspend fun reportVideo(videoId: String)
    suspend fun deleteVideo(videoId: String)
    suspend fun blockVideo(videoId: String)
    suspend fun insertTraditions(traditions: List<Tradition>)
    suspend fun insertPosts(posts: List<Post>)
    suspend fun insertPost(post: Post)
    suspend fun likePost(postId: String)
    suspend fun reportPost(postId: String)
    suspend fun deletePost(postId: String)
    suspend fun blockPost(postId: String)
    
    suspend fun reportComment(commentId: String)
    suspend fun insertComment(comment: Comment)
    fun getCommentsForVideo(videoId: String): Flow<List<Comment>>
    fun getCommentsForPost(postId: String): Flow<List<Comment>>
    
    suspend fun insertGroups(groups: List<Group>)

    suspend fun getPreference(key: String): UserPreference?
    suspend fun savePreference(key: String, value: String)
    suspend fun deletePreference(key: String)

    suspend fun fetchRemoteVideos(): List<Video>
    suspend fun searchRemoteVideos(queryText: String): List<Video>
    suspend fun saveRemoteVideo(video: Video): Boolean
    fun observeRemoteVideos(): Flow<List<Video>>

    // Recent Filters
    val recentFilters: Flow<List<SavedFilter>>
    suspend fun saveFilter(filter: SavedFilter)
    suspend fun deleteSavedFilter(filterId: Int)
    suspend fun clearRecentFilters()

    // Video Collections
    val allCollections: Flow<List<VideoCollection>>
    suspend fun insertCollection(collection: VideoCollection)
    suspend fun deleteCollection(id: String)

    // Watch History
    val watchHistory: Flow<List<WatchHistory>>
    suspend fun getWatchHistoryForVideo(videoId: String): WatchHistory?
    suspend fun insertWatchHistory(history: WatchHistory)
    suspend fun deleteWatchHistory(videoId: String)
    suspend fun clearWatchHistory()

    // Offline Videos
    val allOfflineVideos: Flow<List<OfflineVideo>>
    suspend fun getOfflineVideo(videoId: String): OfflineVideo?
    suspend fun insertOfflineVideo(offlineVideo: OfflineVideo)
    suspend fun deleteOfflineVideo(videoId: String)

    // Favorite Videos
    val allFavoriteVideos: Flow<List<FavoriteVideo>>
    suspend fun insertFavoriteVideo(favoriteVideo: FavoriteVideo)
    suspend fun deleteFavoriteVideo(videoId: String)
    suspend fun isFavoriteVideo(videoId: String): Boolean

    // Studio Drafts
    val studioDrafts: Flow<List<StudioDraft>>
    suspend fun saveStudioDraft(draft: StudioDraft)
    suspend fun deleteStudioDraft(draftId: String)

    // Spiritual Practice Logs (Méditation & Lecture Spirituelle)
    val allSpiritualPracticeLogs: Flow<List<SpiritualPracticeLog>>
    fun getSpiritualPracticeLogsByDate(date: String): Flow<List<SpiritualPracticeLog>>
    fun getTotalPracticeMinutesByDate(date: String): Flow<Int?>
    suspend fun insertSpiritualPracticeLog(log: SpiritualPracticeLog)
    suspend fun deleteSpiritualPracticeLog(logId: String)
}

