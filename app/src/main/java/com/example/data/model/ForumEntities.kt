package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
@Entity(tableName = "forum_categories")
data class ForumCategory(
    @PrimaryKey @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val iconName: String = "Forum",
    val traditionId: String? = null,
    val colorHex: String = "#3B82F6",
    val threadsCount: Int = 0,
    val postsCount: Int = 0,
    val isGeneralTopic: Boolean = false
)

@IgnoreExtraProperties
@Entity(tableName = "forum_threads")
data class ForumThread(
    @PrimaryKey @DocumentId val id: String = "",
    val categoryId: String = "",
    val categoryTitle: String = "",
    val traditionId: String? = null,
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String? = null,
    val authorRole: String = "Membre", // "Membre", "Modérateur", "Érudit", "Guide Spirituel"
    val title: String = "",
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val upvotes: Int = 0,
    val downvotes: Int = 0,
    val userVote: Int = 0, // 1 for upvoted, -1 for downvoted, 0 for neutral
    val repliesCount: Int = 0,
    val viewsCount: Int = 0,
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val reportCount: Int = 0,
    val reportReason: String? = null,
    val isBlocked: Boolean = false,
    val tags: List<String> = emptyList()
)

@IgnoreExtraProperties
@Entity(tableName = "forum_replies")
data class ForumReply(
    @PrimaryKey @DocumentId val id: String = "",
    val threadId: String = "",
    val parentId: String? = null,
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String? = null,
    val authorRole: String = "Membre",
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val upvotes: Int = 0,
    val downvotes: Int = 0,
    val userVote: Int = 0,
    val reportCount: Int = 0,
    val reportReason: String? = null,
    val isBlocked: Boolean = false
)
