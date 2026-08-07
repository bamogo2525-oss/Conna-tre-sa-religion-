package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entité Room représentant un enregistrement de temps de méditation,
 * de lecture spirituelle, de prière ou d'étude quotidienne.
 */
@Entity(tableName = "spiritual_practice_logs")
data class SpiritualPracticeLog(
    @PrimaryKey val id: String = "practice_${System.currentTimeMillis()}_${(1000..9999).random()}",
    val practiceType: String = PRACTICE_TYPE_MEDITATION, // Méditation, Lecture spirituelle, Prière, Étude
    val durationMinutes: Int = 15,
    val dateString: String = "", // au format ISO YYYY-MM-DD (ex: "2026-08-07")
    val titleOrTopic: String = "", // ex: "Méditation sur la paix", "Lecture de l'Évangile"
    val notes: String = "", // Réflexions ou notes personnelles
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        const val PRACTICE_TYPE_MEDITATION = "Méditation"
        const val PRACTICE_TYPE_READING = "Lecture spirituelle"
        const val PRACTICE_TYPE_PRAYER = "Prière"
        const val PRACTICE_TYPE_STUDY = "Étude & Réflexion"
    }
}
