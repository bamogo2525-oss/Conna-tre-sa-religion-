package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
@Entity(tableName = "posts")
data class Post(
    @PrimaryKey @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String? = null,
    val text: String = "",
    val imageUrl: String? = null,
    val videoUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val sharesCount: Int = 0,
    val religionId: String? = null, // null pour posts généraux/évangélisation
    val category: String = "General", // General, Evangelization, Debate
    val hashtags: List<String> = emptyList(),
    val reportCount: Int = 0,
    val isBlocked: Boolean = false
)

@IgnoreExtraProperties
@Entity(tableName = "comments")
data class Comment(
    @PrimaryKey @DocumentId val id: String = "",
    val postId: String = "",
    val videoId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatar: String? = null,
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val reportCount: Int = 0,
    val isBlocked: Boolean = false
)

@IgnoreExtraProperties
@Entity(tableName = "groups")
data class Group(
    @PrimaryKey @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val ownerId: String = "",
    val membersCount: Int = 0,
    val religionId: String? = null,
    val isPrivate: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@IgnoreExtraProperties
@Entity(tableName = "group_members", primaryKeys = ["groupId", "userId"])
data class GroupMember(
    val groupId: String,
    val userId: String,
    val role: String = ROLE_MEMBER, // OWNER, ADMIN, MODERATOR, MEMBER
    val joinedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val ROLE_OWNER = "OWNER"
        const val ROLE_ADMIN = "ADMIN"
        const val ROLE_MODERATOR = "MODERATOR"
        const val ROLE_MEMBER = "MEMBER"
    }
}
