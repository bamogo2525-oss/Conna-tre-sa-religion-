package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Entity(tableName = "traditions")
data class Tradition(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val colorHex: String,
    val iconEmoji: String
)

@IgnoreExtraProperties
@Entity(tableName = "videos")
data class Video(
    @PrimaryKey @DocumentId val id: String = "",
    val title: String = "",
    val author: String = "",
    val duration: String = "0:00",
    val traditionId: String = "general",
    val views: Int = 0,
    val thumbnail: String = "",
    val type: String = "teaching", // teaching, testimony, prayer, song
    val category: String = CATEGORY_GENERAL,
    val timestamp: Long = System.currentTimeMillis(),
    val isShort: Boolean = false,
    val videoUrl: String = "",
    val description: String = "",
    val tags: List<String> = emptyList(),
    val transcription: String? = null,
    val reportCount: Int = 0,
    val likes: Int = 120,
    val isBlocked: Boolean = false
) {
    companion object {
        const val CATEGORY_GENERAL = "General"
        const val CATEGORY_EVANGELIZATION = "Evangelization"
        const val CATEGORY_DEBATE = "Debate"
        const val CATEGORY_SHORTS = "Shorts"
        const val CATEGORY_LIVE = "Live"
    }
}

@Entity(tableName = "user_preferences")
data class UserPreference(
    @PrimaryKey val key: String,
    val value: String // Can store JSON strings for complex preferences
)

@Entity(tableName = "video_collections")
data class VideoCollection(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val description: String = "",
    val traditionId: String = "general", // e.g., "christian", "islam", "judaism", "buddhism", "hinduism", "general"
    val videoIds: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_filters")
data class SavedFilter(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val searchQuery: String = "",
    val selectedCategory: String = "Toutes",
    val selectedTradition: String = "Toutes",
    val selectedFeaturesJson: String = "", // Comma separated features
    val maxDurationMinutes: Float = 60f,
    val maxDistanceKm: Float = 50f,
    val minRating: Float = 0f,
    val selectedDatePeriod: String = "Toutes les dates",
    val sortOptionName: String = "PERTINENCE",
    val aiPromptQuery: String = "",
    val isAiFilterActive: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_history")
data class WatchHistory(
    @PrimaryKey val videoId: String,
    val lastPositionMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_videos")
data class OfflineVideo(
    @PrimaryKey val videoId: String,
    val title: String,
    val author: String,
    val duration: String,
    val thumbnail: String,
    val videoUrl: String,
    val filePath: String,
    val sizeBytes: Long,
    val progress: Int = 100,
    val status: String = "downloaded",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_videos")
data class FavoriteVideo(
    @PrimaryKey val videoId: String,
    val timestamp: Long = System.currentTimeMillis()
)

