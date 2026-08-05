package com.example.data.model

/**
 * Définit les types de contenus disponibles dans l'application.
 */
enum class ContentCategory {
    /** Contenu spécifique à une religion (visible uniquement par les membres ou via recherche spécifique) */
    RELIGIOUS_SPECIFIC,
    
    /** Contenu d'évangélisation (ouvert et suggéré à toutes les religions) */
    EVANGELIZATION,
    
    /** Espace de débat et d'échange (ouvert à tous) */
    DEBATE,
    
    /** Contenu généraliste ou informatif */
    GENERAL
}

/**
 * Représente un contenu (vidéo, article, etc.) avec son type et sa religion associée.
 */
data class ContentMetadata(
    val id: String,
    val title: String,
    val category: ContentCategory,
    val religionId: String? = null // null pour évangélisation, débats ou général
)
