package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SentiersRepository
import com.example.data.model.Tradition
import com.example.data.model.Video
import com.example.data.model.Post
import com.example.data.model.Group
import com.example.data.model.User
import com.example.data.model.SavedFilter
import com.example.data.model.ScheduledLive
import com.example.data.model.VideoCollection
import com.example.data.model.WatchHistory
import com.example.data.model.OfflineVideo
import com.example.data.model.FavoriteVideo
import com.example.data.model.Comment
import com.example.data.model.ForumCategory
import com.example.data.model.ForumThread
import com.example.data.model.ForumReply
import com.example.ui.filter.FilterState
import com.example.ui.filter.toSavedFilter
import com.example.service.TranscriptionService
import com.example.service.ModerationService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest

class MainViewModel(private val repository: SentiersRepository) : ViewModel() {

    private val _selectedReligion = MutableStateFlow<String?>(null)
    val selectedReligion = _selectedReligion.asStateFlow()

    private val _themeMode = MutableStateFlow<com.example.ui.theme.ThemeMode>(com.example.ui.theme.ThemeMode.SYSTEM)
    val themeMode = _themeMode.asStateFlow()

    fun setThemeMode(mode: com.example.ui.theme.ThemeMode) {
        viewModelScope.launch {
            _themeMode.value = mode
            repository.savePreference("theme_mode", mode.name)
        }
    }

    val traditions: StateFlow<List<Tradition>> = repository.allTraditions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val latestVideos: StateFlow<List<Video>> = _selectedReligion.flatMapLatest { religion ->
        if (religion == null) {
            repository.latestVideos
        } else {
            repository.getFilteredVideos(religion)
        }
    }.flatMapLatest { list ->
        kotlinx.coroutines.flow.flowOf(list.filter { !it.isBlocked })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shorts: StateFlow<List<Video>> = repository.shorts
        .flatMapLatest { list ->
            kotlinx.coroutines.flow.flowOf(list.filter { !it.isBlocked })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val posts: StateFlow<List<Post>> = repository.allPosts
        .flatMapLatest { list ->
            kotlinx.coroutines.flow.flowOf(list.filter { !it.isBlocked })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groups: StateFlow<List<Group>> = repository.allGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCollections: StateFlow<List<VideoCollection>> = repository.allCollections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentFilters: StateFlow<List<SavedFilter>> = repository.recentFilters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<WatchHistory>> = repository.watchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveWatchProgress(videoId: String, currentPositionMs: Long, totalDurationMs: Long) {
        viewModelScope.launch {
            repository.insertWatchHistory(
                WatchHistory(
                    videoId = videoId,
                    lastPositionMs = currentPositionMs,
                    totalDurationMs = totalDurationMs,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
        }
    }

    fun deleteWatchHistoryEntry(videoId: String) {
        viewModelScope.launch {
            repository.deleteWatchHistory(videoId)
        }
    }

    val allOfflineVideos: StateFlow<List<OfflineVideo>> = repository.allOfflineVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteVideos: StateFlow<List<FavoriteVideo>> = repository.allFavoriteVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studioDrafts: StateFlow<List<com.example.data.model.StudioDraft>> = repository.studioDrafts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spiritualPracticeLogs: StateFlow<List<com.example.data.model.SpiritualPracticeLog>> = repository.allSpiritualPracticeLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveDraft(draft: com.example.data.model.StudioDraft, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveStudioDraft(draft)
            onComplete()
        }
    }

    fun deleteDraft(draftId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteStudioDraft(draftId)
            onComplete()
        }
    }

    fun saveSpiritualPracticeLog(log: com.example.data.model.SpiritualPracticeLog, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insertSpiritualPracticeLog(log)
            onComplete()
        }
    }

    fun deleteSpiritualPracticeLog(logId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteSpiritualPracticeLog(logId)
            onComplete()
        }
    }

    private val _journalEntries = MutableStateFlow<List<SpiritualJournalEntry>>(
        listOf(
            SpiritualJournalEntry(
                title = "Méditation sur la Paix Intérieure",
                content = "Aujourd'hui, j'ai médité sur le silence et l'apaisement de l'esprit. La respiration consciente apporte une grande clarté.",
                tradition = "Bouddhisme"
            ),
            SpiritualJournalEntry(
                title = "Gratitude du Matin",
                content = "Reconnaissant pour les enseignements partagés et la bienveillance de la communauté interreligieuse.",
                tradition = "Interreligieux"
            )
        )
    )
    val journalEntries: StateFlow<List<SpiritualJournalEntry>> = _journalEntries.asStateFlow()

    fun addJournalEntry(title: String, content: String, tradition: String) {
        val entry = SpiritualJournalEntry(title = title, content = content, tradition = tradition)
        _journalEntries.value = listOf(entry) + _journalEntries.value
    }

    fun deleteJournalEntry(id: String) {
        _journalEntries.value = _journalEntries.value.filter { it.id != id }
    }

    fun toggleFavoriteVideo(videoId: String) {
        viewModelScope.launch {
            val isFav = favoriteVideos.value.any { it.videoId == videoId }
            if (isFav) {
                repository.deleteFavoriteVideo(videoId)
            } else {
                repository.insertFavoriteVideo(FavoriteVideo(videoId))
            }
        }
    }

    fun downloadVideo(video: Video) {
        viewModelScope.launch {
            val existing = repository.getOfflineVideo(video.id)
            if (existing != null && (existing.status == "downloaded" || existing.status == "downloading")) {
                return@launch
            }

            val mockSize = (10..50).random().toLong() * 1024 * 1024 // 10 to 50 MB
            val offlineVideo = OfflineVideo(
                videoId = video.id,
                title = video.title,
                author = video.author,
                duration = video.duration,
                thumbnail = video.thumbnail,
                videoUrl = video.videoUrl,
                filePath = "local_${video.id}.mp4",
                sizeBytes = mockSize,
                progress = 0,
                status = "downloading",
                timestamp = System.currentTimeMillis()
            )
            repository.insertOfflineVideo(offlineVideo)

            // Simulate progress update in a coroutine
            launch {
                for (p in 10..100 step 20) {
                    kotlinx.coroutines.delay(600)
                    val updated = offlineVideo.copy(
                        progress = p,
                        status = if (p == 100) "downloaded" else "downloading"
                    )
                    repository.insertOfflineVideo(updated)
                }
            }
        }
    }

    fun deleteOfflineVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteOfflineVideo(videoId)
        }
    }

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser = _currentUser.asStateFlow()

    private val _scheduledLives = MutableStateFlow<List<ScheduledLive>>(
        listOf(
            ScheduledLive(
                id = "live_sched_1",
                creatorId = "u1",
                creatorName = "Pasteur Paul",
                title = "Grand Culte de Louange & Enseignement",
                description = "Rejoignez-nous pour un moment intense de prière et d'édification spirituelle sur le thème de la Foi.",
                scheduledTimestamp = System.currentTimeMillis() + (2 * 3600 * 1000 + 45 * 60 * 1000), // In 2h 45m
                category = "Culte & Enseignement",
                subscriberCount = 248,
                isNotificationSubscribed = false
            ),
            ScheduledLive(
                id = "live_sched_2",
                creatorId = "u1",
                creatorName = "Pasteur Paul",
                title = "Prière du Soir & Veillée d'Intercession",
                description = "Un temps d'intercession communautaire pour les malades, les familles et la paix.",
                scheduledTimestamp = System.currentTimeMillis() + (24 * 3600 * 1000), // Tomorrow
                category = "Prière & Intercession",
                subscriberCount = 182,
                isNotificationSubscribed = true
            )
        )
    )
    val scheduledLives = _scheduledLives.asStateFlow()
        .flatMapLatest { list ->
            kotlinx.coroutines.flow.flowOf(list.filter { !it.isBlocked })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun scheduleLive(
        title: String,
        description: String,
        scheduledTimestamp: Long,
        category: String = "Culte & Enseignement"
    ) {
        viewModelScope.launch {
            val user = _currentUser.value
            val newLive = ScheduledLive(
                id = "live_sched_${System.currentTimeMillis()}",
                creatorId = user?.id ?: "u1",
                creatorName = user?.name ?: "Créateur",
                creatorAvatarUrl = user?.avatarUrl,
                title = title,
                description = description,
                scheduledTimestamp = scheduledTimestamp,
                category = category,
                subscriberCount = 1
            )
            
            // Automated context moderation for scheduled lives
            // We can reuse checkVideoContext as it has title and description
            val tempVideo = Video(title = title, description = description)
            val isAppropriate = moderationService.checkVideoContext(tempVideo)
            
            val moderatedLive = if (!isAppropriate) {
                newLive.copy(isBlocked = true)
            } else {
                newLive
            }
            
            _scheduledLives.value = listOf(moderatedLive) + _scheduledLives.value
        }
    }

    fun toggleLiveNotification(liveId: String) {
        _scheduledLives.value = _scheduledLives.value.map { live ->
            if (live.id == liveId) {
                val newSubscribed = !live.isNotificationSubscribed
                val newCount = if (newSubscribed) live.subscriberCount + 1 else (live.subscriberCount - 1).coerceAtLeast(0)
                live.copy(
                    isNotificationSubscribed = newSubscribed,
                    subscriberCount = newCount
                )
            } else {
                live
            }
        }
    }

    fun deleteScheduledLive(liveId: String) {
        _scheduledLives.value = _scheduledLives.value.filter { it.id != liveId }
    }

    fun reportLive(liveId: String) {
        _scheduledLives.value = _scheduledLives.value.map { live ->
            if (live.id == liveId) {
                val newCount = live.reportCount + 1
                live.copy(
                    reportCount = newCount,
                    isBlocked = live.isBlocked || newCount >= 2
                )
            } else {
                live
            }
        }
    }

    // FORUM STATE MANAGEMENT
    private val _isModeratorMode = MutableStateFlow(true)
    val isModeratorMode = _isModeratorMode.asStateFlow()

    fun toggleModeratorMode() {
        _isModeratorMode.value = !_isModeratorMode.value
    }

    private val _forumCategories = MutableStateFlow<List<ForumCategory>>(
        listOf(
            ForumCategory("cat_interfaith", "Dialogue & Œcuménisme", "Échanges fraternels et réflexions croisées entre traditions", "Groups", null, "#8B5CF6", 14, 86, false),
            ForumCategory("cat_christianity", "Christianisme & Évangile", "Théologie biblique, prière, écriture sainte et foi chrétienne", "Cross", "christian", "#3B82F6", 24, 142, false),
            ForumCategory("cat_islam", "Islam & Spiritualité", "Tafsir, Sounnah, spiritualité soufie et éthique islamique", "Mosque", "islam", "#10B981", 18, 98, false),
            ForumCategory("cat_buddhism", "Bouddhisme & Méditation", "Dharma, méditation Vipassana, philosophie zen et pleine conscience", "SelfImprovement", "buddhism", "#F59E0B", 15, 76, false),
            ForumCategory("cat_judaism", "Judaïsme & Sagesse", "Torah, Talmud, éthique prophétique et pensée juive", "MenuBook", "judaism", "#6366F1", 12, 64, false),
            ForumCategory("cat_hinduism", "Hindouisme & Védanta", "Upanishads, Bhagavad-Gita et philosophie védique", "AutoAwesome", "hinduism", "#EC4899", 10, 52, false),
            ForumCategory("cat_prayer", "Prière & Contemplation", "Demandes de prières, témoignages et soutien spirituel", "Favorite", null, "#EF4444", 32, 210, true),
            ForumCategory("cat_ethics", "Éthique, Société & Jeunesse", "Sujets contemporains, éthique sociale et vivre sa foi", "Public", null, "#14B8A6", 21, 115, true)
        )
    )
    val forumCategories = _forumCategories.asStateFlow()

    private val _forumThreads = MutableStateFlow<List<ForumThread>>(
        listOf(
            ForumThread(
                id = "thread_1",
                categoryId = "cat_interfaith",
                categoryTitle = "Dialogue & Œcuménisme",
                authorName = "Équipe Modération",
                authorRole = "Modérateur",
                title = "Charte d'Éthique & Respect du Forum Sentiers",
                content = "Bienvenue sur les forums Sentiers. Cet espace est dédié à l'écoute fraternelle et au dialogue constructif entre toutes les sensibilités spirituelles. Le prosélytisme agressif et le dénigrement sont strictement interdits.",
                timestamp = System.currentTimeMillis() - 86400000 * 3,
                upvotes = 94,
                downvotes = 1,
                repliesCount = 6,
                viewsCount = 1420,
                isPinned = true,
                tags = listOf("Charte", "Règles", "Modération")
            ),
            ForumThread(
                id = "thread_2",
                categoryId = "cat_interfaith",
                categoryTitle = "Dialogue & Œcuménisme",
                authorName = "Sœur Marie",
                authorRole = "Érudit",
                title = "Le sens de la souffrance et la compassion dans nos traditions",
                content = "Comment vos écritures et enseignements abordent-ils le mystère de l'épreuve ? Dans le christianisme, la souffrance trouve son sens dans l'amour du Christ et l'espérance de la Résurrection. J'aimerais découvrir les perspectives bouddhistes et islamiques.",
                timestamp = System.currentTimeMillis() - 3600000 * 5,
                upvotes = 42,
                downvotes = 1,
                repliesCount = 3,
                viewsCount = 580,
                tags = listOf("Théologie", "Compassion", "Épreuves")
            ),
            ForumThread(
                id = "thread_3",
                categoryId = "cat_prayer",
                categoryTitle = "Prière & Contemplation",
                authorName = "Maître Tenzin",
                authorRole = "Guide Spirituel",
                title = "La prière du cœur et le silence contemplatif quotidien",
                content = "Le silence est le berceau de la paix divine. Quelles sont vos disciplines pour cultiver un espace de recueillement intérieur dans la journée ?",
                timestamp = System.currentTimeMillis() - 3600000 * 12,
                upvotes = 38,
                downvotes = 0,
                repliesCount = 2,
                viewsCount = 410,
                tags = listOf("Prière", "Méditation", "Silence")
            ),
            ForumThread(
                id = "thread_4",
                categoryId = "cat_islam",
                categoryTitle = "Islam & Spiritualité",
                authorName = "Imam Ousmane",
                authorRole = "Modérateur",
                title = "Al-Rahman (Le Tout Miséricordieux) et l'éthique du voisin",
                content = "La miséricorde divine nous enjoint à faire preuve de bonté et de patience envers chacun. Comment concrétiser cette miséricorde au quotidien ?",
                timestamp = System.currentTimeMillis() - 3600000 * 18,
                upvotes = 31,
                downvotes = 2,
                repliesCount = 2,
                viewsCount = 320,
                tags = listOf("Coran", "Miséricorde", "Éthique")
            ),
            ForumThread(
                id = "thread_5",
                categoryId = "cat_ethics",
                categoryTitle = "Éthique, Société & Jeunesse",
                authorName = "Gabriel M.",
                authorRole = "Membre",
                title = "Vivre sa foi à l'ère des réseaux sociaux et de la vitesse",
                content = "Comment concilier une quête spirituelle authentique avec les sollicitations permanentes du monde numérique ?",
                timestamp = System.currentTimeMillis() - 3600000 * 24,
                upvotes = 27,
                downvotes = 1,
                repliesCount = 3,
                viewsCount = 290,
                tags = listOf("Jeunesse", "Technologie", "Discipline")
            )
        )
    )
    val forumThreads = _forumThreads.asStateFlow()

    private val _forumReplies = MutableStateFlow<Map<String, List<ForumReply>>>(
        mapOf(
            "thread_2" to listOf(
                ForumReply("r2_1", "thread_2", null, "u2", "Maître Tenzin", null, "Guide Spirituel", "Dans le Bouddhisme, la souffrance (Dukkha) naît de l'attachement. La compassion active (Karuna) consiste à soulager la souffrance de tous les êtres sans distinction.", System.currentTimeMillis() - 3600000 * 4, 19, 0),
                ForumReply("r2_2", "thread_2", null, "u3", "Imam Ousmane", null, "Modérateur", "En Islam, l'épreuve est perçue comme un moyen d'élévation et un rappel de notre dépendance envers le Créateur. 'À côté de la difficulté, il y a la facilité'.", System.currentTimeMillis() - 3600000 * 3, 16, 1),
                ForumReply("r2_3", "thread_2", null, "u4", "David Goldstein", null, "Membre", "Le Livre de Job illustre la grandeur de la foi qui persists malgré l'incompréhension devant l'épreuve.", System.currentTimeMillis() - 3600000 * 2, 11, 0)
            ),
            "thread_3" to listOf(
                ForumReply("r3_1", "thread_3", null, "u5", "Frère Jean", null, "Membre", "La répétition de la Prière de Jésus au rythme du souffle me permet de rester uni à Dieu pendant mon travail.", System.currentTimeMillis() - 3600000 * 10, 15, 0),
                ForumReply("r3_2", "thread_3", null, "u6", "Amina K.", null, "Membre", "Le Dhikr (souvenir de Dieu) matin et soir procure un apaisement profond au cœur.", System.currentTimeMillis() - 3600000 * 8, 12, 0)
            )
        )
    )
    val forumReplies = _forumReplies.asStateFlow()

    fun createForumThread(categoryId: String, title: String, content: String, tags: List<String> = emptyList(), traditionId: String? = null) {
        val user = _currentUser.value
        val category = _forumCategories.value.find { it.id == categoryId }
        val newThread = ForumThread(
            id = "thread_${System.currentTimeMillis()}",
            categoryId = categoryId,
            categoryTitle = category?.title ?: "Général",
            traditionId = traditionId ?: category?.traditionId,
            authorId = user?.id ?: "u1",
            authorName = user?.name ?: "Utilisateur Démo",
            authorAvatar = user?.avatarUrl,
            authorRole = if (_isModeratorMode.value) "Modérateur" else "Membre",
            title = title,
            content = content,
            timestamp = System.currentTimeMillis(),
            upvotes = 1,
            downvotes = 0,
            userVote = 1,
            repliesCount = 0,
            viewsCount = 1,
            tags = tags
        )

        _forumThreads.value = listOf(newThread) + _forumThreads.value
        _forumCategories.value = _forumCategories.value.map { cat ->
            if (cat.id == categoryId) cat.copy(threadsCount = cat.threadsCount + 1, postsCount = cat.postsCount + 1)
            else cat
        }
    }

    fun replyToForumThread(threadId: String, content: String, parentId: String? = null) {
        val user = _currentUser.value
        val newReply = ForumReply(
            id = "reply_${System.currentTimeMillis()}",
            threadId = threadId,
            parentId = parentId,
            authorId = user?.id ?: "u1",
            authorName = user?.name ?: "Utilisateur Démo",
            authorAvatar = user?.avatarUrl,
            authorRole = if (_isModeratorMode.value) "Modérateur" else "Membre",
            content = content,
            timestamp = System.currentTimeMillis(),
            upvotes = 1,
            userVote = 1
        )

        val currentMap = _forumReplies.value.toMutableMap()
        val list = (currentMap[threadId] ?: emptyList()) + newReply
        currentMap[threadId] = list
        _forumReplies.value = currentMap

        _forumThreads.value = _forumThreads.value.map { thread ->
            if (thread.id == threadId) thread.copy(repliesCount = thread.repliesCount + 1)
            else thread
        }
    }

    fun voteThread(threadId: String, isUpvote: Boolean) {
        _forumThreads.value = _forumThreads.value.map { thread ->
            if (thread.id == threadId) {
                val targetVote = if (isUpvote) 1 else -1
                val newVote = if (thread.userVote == targetVote) 0 else targetVote
                var newUpvotes = thread.upvotes
                var newDownvotes = thread.downvotes

                if (thread.userVote == 1) newUpvotes -= 1
                if (thread.userVote == -1) newDownvotes -= 1

                if (newVote == 1) newUpvotes += 1
                if (newVote == -1) newDownvotes += 1

                thread.copy(
                    upvotes = newUpvotes.coerceAtLeast(0),
                    downvotes = newDownvotes.coerceAtLeast(0),
                    userVote = newVote
                )
            } else thread
        }
    }

    fun voteReply(threadId: String, replyId: String, isUpvote: Boolean) {
        val currentMap = _forumReplies.value.toMutableMap()
        val list = currentMap[threadId] ?: return
        val updatedList = list.map { reply ->
            if (reply.id == replyId) {
                val targetVote = if (isUpvote) 1 else -1
                val newVote = if (reply.userVote == targetVote) 0 else targetVote
                var newUpvotes = reply.upvotes
                var newDownvotes = reply.downvotes

                if (reply.userVote == 1) newUpvotes -= 1
                if (reply.userVote == -1) newDownvotes -= 1

                if (newVote == 1) newUpvotes += 1
                if (newVote == -1) newDownvotes += 1

                reply.copy(
                    upvotes = newUpvotes.coerceAtLeast(0),
                    downvotes = newDownvotes.coerceAtLeast(0),
                    userVote = newVote
                )
            } else reply
        }
        currentMap[threadId] = updatedList
        _forumReplies.value = currentMap
    }

    fun reportThread(threadId: String, reason: String) {
        _forumThreads.value = _forumThreads.value.map { thread ->
            if (thread.id == threadId) {
                val newReportCount = thread.reportCount + 1
                thread.copy(
                    reportCount = newReportCount,
                    reportReason = reason,
                    isBlocked = thread.isBlocked || newReportCount >= 3
                )
            } else thread
        }
    }

    fun reportReply(threadId: String, replyId: String, reason: String) {
        val currentMap = _forumReplies.value.toMutableMap()
        val list = currentMap[threadId] ?: return
        val updatedList = list.map { reply ->
            if (reply.id == replyId) {
                val newReportCount = reply.reportCount + 1
                reply.copy(
                    reportCount = newReportCount,
                    reportReason = reason,
                    isBlocked = reply.isBlocked || newReportCount >= 3
                )
            } else reply
        }
        currentMap[threadId] = updatedList
        _forumReplies.value = currentMap
    }

    fun pinThread(threadId: String) {
        _forumThreads.value = _forumThreads.value.map { thread ->
            if (thread.id == threadId) thread.copy(isPinned = !thread.isPinned)
            else thread
        }
    }

    fun lockThread(threadId: String) {
        _forumThreads.value = _forumThreads.value.map { thread ->
            if (thread.id == threadId) thread.copy(isLocked = !thread.isLocked)
            else thread
        }
    }

    fun deleteThread(threadId: String) {
        _forumThreads.value = _forumThreads.value.filter { it.id != threadId }
    }

    fun deleteReply(threadId: String, replyId: String) {
        val currentMap = _forumReplies.value.toMutableMap()
        val list = currentMap[threadId] ?: return
        currentMap[threadId] = list.filter { it.id != replyId }
        _forumReplies.value = currentMap

        _forumThreads.value = _forumThreads.value.map { thread ->
            if (thread.id == threadId) thread.copy(repliesCount = (thread.repliesCount - 1).coerceAtLeast(0))
            else thread
        }
    }

    fun dismissThreadReport(threadId: String) {
        _forumThreads.value = _forumThreads.value.map { thread ->
            if (thread.id == threadId) thread.copy(reportCount = 0, reportReason = null, isBlocked = false)
            else thread
        }
    }

    fun dismissReplyReport(threadId: String, replyId: String) {
        val currentMap = _forumReplies.value.toMutableMap()
        val list = currentMap[threadId] ?: return
        val updatedList = list.map { reply ->
            if (reply.id == replyId) reply.copy(reportCount = 0, reportReason = null, isBlocked = false)
            else reply
        }
        currentMap[threadId] = updatedList
        _forumReplies.value = currentMap
    }

    private val _isPremiumTrialActive = MutableStateFlow(true)
    val isPremiumTrialActive = _isPremiumTrialActive.asStateFlow()

    private val transcriptionService = TranscriptionService()
    private val moderationService = ModerationService()

    private val _transcribingVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val transcribingVideoIds = _transcribingVideoIds.asStateFlow()

    fun generateTranscriptionForVideo(video: Video) {
        viewModelScope.launch {
            if (_transcribingVideoIds.value.contains(video.id)) return@launch
            _transcribingVideoIds.value = _transcribingVideoIds.value + video.id
            try {
                val transcriptionText = transcriptionService.generateTranscription(video)
                val updatedVideo = video.copy(transcription = transcriptionText)
                repository.insertVideos(listOf(updatedVideo))
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "Erreur transcription", e)
            } finally {
                _transcribingVideoIds.value = _transcribingVideoIds.value - video.id
            }
        }
    }

    fun saveCollection(id: String?, name: String, description: String, traditionId: String, videoIds: List<String> = emptyList()) {
        viewModelScope.launch {
            val finalId = id ?: "col_${System.currentTimeMillis()}"
            val newCollection = VideoCollection(
                id = finalId,
                name = name,
                description = description,
                traditionId = traditionId,
                videoIds = videoIds
            )
            repository.insertCollection(newCollection)
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            repository.deleteCollection(collectionId)
        }
    }

    fun addVideoToCollection(collectionId: String, videoId: String) {
        viewModelScope.launch {
            val collections = allCollections.value
            val collection = collections.find { it.id == collectionId } ?: return@launch
            if (!collection.videoIds.contains(videoId)) {
                val updated = collection.copy(videoIds = collection.videoIds + videoId)
                repository.insertCollection(updated)
            }
        }
    }

    fun removeVideoFromCollection(collectionId: String, videoId: String) {
        viewModelScope.launch {
            val collections = allCollections.value
            val collection = collections.find { it.id == collectionId } ?: return@launch
            if (collection.videoIds.contains(videoId)) {
                val updated = collection.copy(videoIds = collection.videoIds - videoId)
                repository.insertCollection(updated)
            }
        }
    }

    fun updateCollectionVideos(collectionId: String, videoIds: List<String>) {
        viewModelScope.launch {
            val collections = allCollections.value
            val collection = collections.find { it.id == collectionId } ?: return@launch
            val updated = collection.copy(videoIds = videoIds)
            repository.insertCollection(updated)
        }
    }

    private val _hasSeenOnboarding = MutableStateFlow<Boolean>(true)
    val hasSeenOnboarding = _hasSeenOnboarding.asStateFlow()

    fun markOnboardingSeen() {
        viewModelScope.launch {
            _hasSeenOnboarding.value = true
            repository.savePreference("has_seen_onboarding", "true")
        }
    }

    init {
        loadPreferences()
        seedDatabase()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            val onboardingPref = repository.getPreference("has_seen_onboarding")
            _hasSeenOnboarding.value = onboardingPref?.value == "true"

            val pref = repository.getPreference("selected_religion")
            _selectedReligion.value = pref?.value
            
            val darkPref = repository.getPreference("theme_mode")
            _themeMode.value = try {
                com.example.ui.theme.ThemeMode.valueOf(darkPref?.value ?: "SYSTEM")
            } catch (e: Exception) {
                com.example.ui.theme.ThemeMode.SYSTEM
            }
            
            // Mock current user for demo
            _currentUser.value = User(
                id = "u1",
                name = "Utilisateur Démo",
                email = "demo@example.com",
                bio = "Chercheur de vérité et passionné de spiritualité.",
                associatedReligionId = pref?.value,
                isVerified = true,
                activityLevel = 42,
                avatarUrl = "https://example.com/avatar.jpg"
            )
            
            // Check trial period (1 year = 31536000000 ms)
            val oneYearMs = 31536000000L
            val currentTime = System.currentTimeMillis()
            _isPremiumTrialActive.value = (currentTime - (_currentUser.value?.createdAt ?: currentTime)) < oneYearMs
        }
    }

    fun selectReligion(religionId: String?) {
        viewModelScope.launch {
            _selectedReligion.value = religionId
            if (religionId != null) {
                repository.savePreference("selected_religion", religionId)
            } else {
                repository.deletePreference("selected_religion")
            }
        }
    }

    fun likePost(postId: String) {
        viewModelScope.launch {
            repository.likePost(postId)
        }
    }

    fun reportPost(postId: String) {
        viewModelScope.launch {
            repository.reportPost(postId)
            // Auto-block if too many reports (simulated)
            val post = posts.value.find { it.id == postId }
            if (post != null && post.reportCount >= 2) {
                repository.blockPost(postId)
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
        }
    }

    fun reportVideo(videoId: String) {
        viewModelScope.launch {
            repository.reportVideo(videoId)
        }
    }

    fun blockVideo(videoId: String) {
        viewModelScope.launch {
            repository.blockVideo(videoId)
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteVideo(videoId)
        }
    }

    fun reportComment(commentId: String) {
        viewModelScope.launch {
            repository.reportComment(commentId)
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun getCommentsForVideo(videoId: String): StateFlow<List<Comment>> {
        return repository.getCommentsForVideo(videoId)
            .flatMapLatest { list ->
                kotlinx.coroutines.flow.flowOf(list.filter { !it.isBlocked })
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun getCommentsForPost(postId: String): StateFlow<List<Comment>> {
        return repository.getCommentsForPost(postId)
            .flatMapLatest { list ->
                kotlinx.coroutines.flow.flowOf(list.filter { !it.isBlocked })
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    fun addComment(text: String, videoId: String? = null, postId: String? = null) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val comment = Comment(
                id = java.util.UUID.randomUUID().toString(),
                postId = postId ?: "",
                videoId = videoId ?: "",
                authorId = user.id,
                authorName = user.name,
                authorAvatar = user.avatarUrl,
                text = text,
                timestamp = System.currentTimeMillis()
            )
            repository.insertComment(comment)
        }
    }

    fun createPost(text: String, category: String = "General") {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val newPost = Post(
                id = java.util.UUID.randomUUID().toString(),
                authorId = user.id,
                authorName = user.name,
                authorAvatar = user.avatarUrl,
                text = text,
                category = category,
                timestamp = System.currentTimeMillis()
            )
            
            // Automated context moderation
            val isAppropriate = moderationService.checkPostContext(newPost)
            if (!isAppropriate) {
                // Post is out of context, we block it immediately
                val moderatedPost = newPost.copy(isBlocked = true)
                repository.insertPost(moderatedPost)
                // We can notify the user or just not show it
            } else {
                repository.insertPost(newPost)
            }
        }
    }

    fun publishVideo(video: Video, onComplete: () -> Unit) {
        viewModelScope.launch {
            // Automated context moderation for videos
            val isAppropriate = moderationService.checkVideoContext(video)
            var moderatedVideo = if (!isAppropriate) {
                video.copy(isBlocked = true)
            } else {
                video
            }
            
            // Auto-generate textual transcript via Gemini API for accessibility & deep-content search
            if (moderatedVideo.transcription.isNullOrBlank()) {
                try {
                    val transcript = transcriptionService.generateTranscription(moderatedVideo)
                    moderatedVideo = moderatedVideo.copy(transcription = transcript)
                } catch (e: Exception) {
                    android.util.Log.e("MainViewModel", "Erreur lors de l'auto-transcription Gemini", e)
                }
            }

            repository.insertVideos(listOf(moderatedVideo))
            com.example.data.firestore.FirestoreService().saveVideo(moderatedVideo)
            onComplete()
        }
    }

    fun updateProfile(name: String, bio: String, avatarUrl: String? = null) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            val updatedUser = user.copy(name = name, bio = bio, avatarUrl = avatarUrl)
            _currentUser.value = updatedUser
            // En production, on sauvegarderait ici dans Room ou Firestore
        }
    }

    fun saveFilter(filterState: FilterState) {
        viewModelScope.launch {
            if (filterState.hasActiveFilters) {
                repository.saveFilter(filterState.toSavedFilter())
            }
        }
    }

    fun deleteSavedFilter(filterId: Int) {
        viewModelScope.launch {
            repository.deleteSavedFilter(filterId)
        }
    }

    fun clearRecentFilters() {
        viewModelScope.launch {
            repository.clearRecentFilters()
        }
    }

    private fun seedDatabase() {
        viewModelScope.launch {
            val initialTraditions = listOf(
                Tradition("christian", "Christianisme", "✝️ La voie de l'amour et de la grâce.", "#D4A24C", "✝️"),
                Tradition("islam", "Islam", "☪️ La voie de la soumission et de la paix.", "#2F8B7C", "☪️"),
                Tradition("judaism", "Judaïsme", "✡️ La voie de l'alliance et de la loi.", "#B76E54", "✡️"),
                Tradition("buddhism", "Bouddhisme", "☸️ La voie de l'éveil et de la compassion.", "#9FA8DA", "☸️"),
                Tradition("hinduism", "Hindouisme", "🕉️ La voie du dharma et de la dévotion.", "#E0A5C9", "🕉️"),
                Tradition("free", "Spiritualité libre", "🌿 La recherche personnelle du sens.", "#9CAF88", "🌿")
            )
            repository.insertTraditions(initialTraditions)

            val sampleVideos = listOf(
                Video("v1", "Le Sermon sur la Montagne", "Pasteur Marc", "12:30", "christian", 1200, "thumb_v1", "teaching"),
                Video("v2", "La Sagesse du Soufisme", "Imam Ahmed", "15:45", "islam", 850, "thumb_v2", "teaching"),
                Video("v3", "Méditation de Pleine Conscience", "Moine Chen", "20:00", "buddhism", 3200, "thumb_v3", "prayer"),
                Video("v4", "Le Sens du Shabbat", "Rabbin David", "18:20", "judaism", 950, "thumb_v4", "teaching"),
                Video("v5", "Débat: Foi et Raison", "Dialogue Inter", "45:00", "free", 5000, "thumb_v5", "debate", Video.CATEGORY_DEBATE),
                Video("v6", "L'Appel de la Foi", "Missionnaire Jean", "10:00", "christian", 1500, "thumb_v6", "evangelization", Video.CATEGORY_EVANGELIZATION),
                Video("s1", "Prière matinale", "Sœur Marie", "00:60", "christian", 15000, "s1", "shorts", Video.CATEGORY_SHORTS, isShort = true),
                Video("s2", "Appel à la prière", "Muezzin", "00:45", "islam", 25000, "s2", "shorts", Video.CATEGORY_SHORTS, isShort = true),
                Video("s3", "Cloche Zen", "Maître Zen", "00:30", "buddhism", 8000, "s3", "shorts", Video.CATEGORY_SHORTS, isShort = true)
            )
            repository.insertVideos(sampleVideos)

            val samplePosts = listOf(
                Post("p1", "u2", "Imam Ahmed", null, "La paix est au cœur de chaque tradition. Partageons ce qui nous unit.", null, null, System.currentTimeMillis() - 3600000, 150, 24, 12, "islam", "General", listOf("Paix", "Unité")),
                Post("p2", "u3", "Sœur Marie", null, "Quelle est votre prière préférée pour commencer la journée ?", null, null, System.currentTimeMillis() - 7200000, 85, 45, 5, "christian", "General", listOf("Prière", "Matin")),
                Post("p3", "u4", "Philosophe Libre", null, "Le débat d'aujourd'hui : Peut-on être spirituel sans religion ?", null, null, System.currentTimeMillis() - 10800000, 320, 156, 80, "free", "Debate", listOf("Débat", "Philosophie"))
            )
            repository.insertPosts(samplePosts)

            val sampleGroups = listOf(
                Group("g1", "Cercle Interreligieux", "Un espace de dialogue respectueux.", null, null, "u1", 1200, "free"),
                Group("g2", "Méditation Matinale", "Pratiquons ensemble chaque matin.", null, null, "u5", 450, "buddhism")
            )
            repository.insertGroups(sampleGroups)

            // Seed default collections
            val sampleCollections = listOf(
                VideoCollection(
                    id = "col_default_1",
                    name = "Sagesse & Enseignements Chrétiens",
                    description = "Une collection d'enseignements profonds sur la foi et l'amour du prochain.",
                    traditionId = "christian",
                    videoIds = listOf("v1", "v6")
                ),
                VideoCollection(
                    id = "col_default_2",
                    name = "Sagesse Orientale & Méditation",
                    description = "Exercices et réflexions autour de l'éveil et de la paix intérieure.",
                    traditionId = "buddhism",
                    videoIds = listOf("v3")
                )
            )
            sampleCollections.forEach {
                repository.insertCollection(it)
            }

            val sampleComments = listOf(
                Comment(
                    id = "c1",
                    videoId = "s1",
                    authorName = "Sœur Marie",
                    text = "Que la paix du Seigneur soit avec nous tous. Merci pour cet enseignement !",
                    timestamp = System.currentTimeMillis() - 600000
                ),
                Comment(
                    id = "c2",
                    videoId = "s1",
                    authorName = "Frère Antoine",
                    text = "Ce passage résonne particulièrement dans mon cœur.",
                    timestamp = System.currentTimeMillis() - 1500000
                )
            )
            sampleComments.forEach {
                repository.insertComment(it)
            }

            // Seed initial Studio Drafts
            val sampleDrafts = listOf(
                com.example.data.model.StudioDraft(
                    id = "draft_sample_1",
                    title = "Sermon : La Force de la Patience",
                    description = "Réflexion guidée sur la paix spirituelle et l'endurance face aux épreuves.",
                    type = "VIDEO",
                    category = "Enseignement",
                    duration = "03:45",
                    tags = "#patience, #sagesse",
                    lastModified = System.currentTimeMillis() - 3600000
                ),
                com.example.data.model.StudioDraft(
                    id = "draft_sample_2",
                    title = "Short : Louange & Gratitude Matinale",
                    description = "Court verset et bénédiction pour débuter la journée.",
                    type = "SHORT",
                    category = "Prière",
                    duration = "00:45",
                    tags = "#short, #gratitude",
                    lastModified = System.currentTimeMillis() - 86400000
                ),
                com.example.data.model.StudioDraft(
                    id = "draft_sample_3",
                    title = "Post : Invitation à la Veillée Fraternelle",
                    description = "Chers membres, nous vous convions à un temps d'échange et de partage virtuel.",
                    type = "POST",
                    category = "Général",
                    duration = "0:00",
                    tags = "#veillée, #fraternité",
                    lastModified = System.currentTimeMillis() - 172800000
                )
            )
            sampleDrafts.forEach {
                repository.saveStudioDraft(it)
            }
        }
    }
}

data class SpiritualJournalEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val tradition: String,
    val timestamp: Long = System.currentTimeMillis()
)

