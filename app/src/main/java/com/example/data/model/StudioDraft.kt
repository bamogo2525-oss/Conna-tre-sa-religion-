package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "studio_drafts")
data class StudioDraft(
    @PrimaryKey val id: String = "draft_${System.currentTimeMillis()}",
    val title: String = "",
    val description: String = "",
    val type: String = "VIDEO", // "VIDEO", "SHORT", "POST", "LIVE"
    val category: String = "Général",
    val mediaUri: String = "",
    val duration: String = "0:00",
    val tags: String = "",
    val lastModified: Long = System.currentTimeMillis()
)
