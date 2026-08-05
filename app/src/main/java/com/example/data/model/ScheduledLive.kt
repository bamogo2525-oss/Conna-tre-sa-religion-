package com.example.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class ScheduledLive(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val creatorAvatarUrl: String? = null,
    val title: String = "",
    val description: String = "",
    val scheduledTimestamp: Long = System.currentTimeMillis() + 86400000L,
    val category: String = "Culte & Enseignement",
    val thumbnail: String? = null,
    val subscriberCount: Int = 0,
    val isNotificationSubscribed: Boolean = false,
    val isLiveNow: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val reportCount: Int = 0,
    val isBlocked: Boolean = false
)
