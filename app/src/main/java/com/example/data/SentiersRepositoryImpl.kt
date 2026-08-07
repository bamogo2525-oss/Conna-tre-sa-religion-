package com.example.data

import com.example.data.firestore.FirestoreService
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
 * Implémentation concrète du Repository combinant la base de données locale (Room)
 * et le service de données distant (Firestore).
 */
class SentiersRepositoryImpl(
    private val dao: SentiersDao,
    private val firestoreService: FirestoreService = FirestoreService()
) : SentiersRepository {

    override val allTraditions: Flow<List<Tradition>> = dao.getAllTraditions()
    override val latestVideos: Flow<List<Video>> = dao.getLatestVideos()
    override val shorts: Flow<List<Video>> = dao.getShorts()
    override val allPosts: Flow<List<Post>> = dao.getAllPosts()
    override val allGroups: Flow<List<Group>> = dao.getAllGroups()

    override fun getFilteredVideos(traditionId: String): Flow<List<Video>> =
        dao.getFilteredVideos(traditionId)

    override fun getVideosByTradition(traditionId: String): Flow<List<Video>> =
        dao.getVideosByTradition(traditionId)

    override suspend fun insertVideos(videos: List<Video>) = dao.insertVideos(videos)
    override suspend fun reportVideo(videoId: String) = dao.reportVideo(videoId)
    override suspend fun deleteVideo(videoId: String) = dao.deleteVideo(videoId)
    override suspend fun blockVideo(videoId: String) = dao.blockVideo(videoId)
    override suspend fun insertTraditions(traditions: List<Tradition>) = dao.insertTraditions(traditions)
    override suspend fun insertPosts(posts: List<Post>) = dao.insertPosts(posts)
    override suspend fun insertPost(post: Post) = dao.insertPost(post)
    override suspend fun likePost(postId: String) = dao.likePost(postId)
    override suspend fun reportPost(postId: String) = dao.reportPost(postId)
    override suspend fun deletePost(postId: String) = dao.deletePost(postId)
    override suspend fun blockPost(postId: String) = dao.blockPost(postId)
    override suspend fun insertGroups(groups: List<Group>) = dao.insertGroups(groups)

    override suspend fun reportComment(commentId: String) = dao.reportComment(commentId)
    override suspend fun insertComment(comment: Comment) = dao.insertComment(comment)
    override fun getCommentsForVideo(videoId: String): Flow<List<Comment>> = dao.getCommentsForVideo(videoId)
    override fun getCommentsForPost(postId: String): Flow<List<Comment>> = dao.getCommentsForPost(postId)

    override suspend fun getPreference(key: String): UserPreference? = dao.getPreference(key)
    override suspend fun savePreference(key: String, value: String) = dao.savePreference(UserPreference(key, value))
    override suspend fun deletePreference(key: String) = dao.deletePreference(key)

    override suspend fun fetchRemoteVideos(): List<Video> = firestoreService.fetchVideos()
    override suspend fun searchRemoteVideos(queryText: String): List<Video> = firestoreService.searchVideos(queryText)
    override suspend fun saveRemoteVideo(video: Video): Boolean = firestoreService.saveVideo(video)
    override fun observeRemoteVideos(): Flow<List<Video>> = firestoreService.observeVideos()

    // Recent Filters
    override val recentFilters: Flow<List<SavedFilter>> = dao.getRecentFilters()
    override suspend fun saveFilter(filter: SavedFilter) = dao.insertSavedFilter(filter)
    override suspend fun deleteSavedFilter(filterId: Int) = dao.deleteSavedFilter(filterId)
    override suspend fun clearRecentFilters() = dao.clearRecentFilters()

    // Video Collections
    override val allCollections: Flow<List<VideoCollection>> = dao.getAllCollections()
    override suspend fun insertCollection(collection: VideoCollection) = dao.insertCollection(collection)
    override suspend fun deleteCollection(id: String) = dao.deleteCollection(id)

    // Watch History
    override val watchHistory: Flow<List<WatchHistory>> = dao.getWatchHistory()
    override suspend fun getWatchHistoryForVideo(videoId: String): WatchHistory? = dao.getWatchHistoryForVideo(videoId)
    override suspend fun insertWatchHistory(history: WatchHistory) = dao.insertWatchHistory(history)
    override suspend fun deleteWatchHistory(videoId: String) = dao.deleteWatchHistory(videoId)
    override suspend fun clearWatchHistory() = dao.clearWatchHistory()

    // Offline Videos
    override val allOfflineVideos: Flow<List<OfflineVideo>> = dao.getAllOfflineVideos()
    override suspend fun getOfflineVideo(videoId: String): OfflineVideo? = dao.getOfflineVideo(videoId)
    override suspend fun insertOfflineVideo(offlineVideo: OfflineVideo) = dao.insertOfflineVideo(offlineVideo)
    override suspend fun deleteOfflineVideo(videoId: String) = dao.deleteOfflineVideo(videoId)

    // Favorite Videos
    override val allFavoriteVideos: Flow<List<FavoriteVideo>> = dao.getAllFavoriteVideos()
    override suspend fun insertFavoriteVideo(favoriteVideo: FavoriteVideo) = dao.insertFavoriteVideo(favoriteVideo)
    override suspend fun deleteFavoriteVideo(videoId: String) = dao.deleteFavoriteVideo(videoId)
    override suspend fun isFavoriteVideo(videoId: String): Boolean = dao.isFavoriteVideo(videoId)

    // Studio Drafts
    override val studioDrafts: Flow<List<StudioDraft>> = dao.getAllStudioDrafts()
    override suspend fun saveStudioDraft(draft: StudioDraft) = dao.insertStudioDraft(draft)
    override suspend fun deleteStudioDraft(draftId: String) = dao.deleteStudioDraft(draftId)

    // Spiritual Practice Logs (Méditation & Lecture Spirituelle)
    override val allSpiritualPracticeLogs: Flow<List<SpiritualPracticeLog>> = dao.getAllSpiritualPracticeLogs()
    override fun getSpiritualPracticeLogsByDate(date: String): Flow<List<SpiritualPracticeLog>> = dao.getSpiritualPracticeLogsByDate(date)
    override fun getTotalPracticeMinutesByDate(date: String): Flow<Int?> = dao.getTotalPracticeMinutesByDate(date)
    override suspend fun insertSpiritualPracticeLog(log: SpiritualPracticeLog) = dao.insertSpiritualPracticeLog(log)
    override suspend fun deleteSpiritualPracticeLog(logId: String) = dao.deleteSpiritualPracticeLog(logId)
}
