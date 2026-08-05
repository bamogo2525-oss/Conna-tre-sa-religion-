package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
@Entity(tableName = "users")
data class User(
    @PrimaryKey @DocumentId val id: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val bio: String? = null,
    val status: String? = null,
    val isOnline: Boolean = false,
    val lastSeen: Long = 0,
    val email: String = "",
    val associatedReligionId: String? = null,
    val isVerified: Boolean = false,
    val badges: List<String> = emptyList(),
    val activityLevel: Int = 1,
    val isCreator: Boolean = false,
    val creatorTitle: String? = null,
    val totalSubscribers: Int = 0,
    val totalViews: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)
