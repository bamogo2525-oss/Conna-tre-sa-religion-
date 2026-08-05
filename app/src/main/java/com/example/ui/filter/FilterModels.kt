package com.example.ui.filter

import com.example.data.model.Video
import com.example.data.model.SavedFilter

/**
 * Options de tri pour le filtre.
 */
enum class SortOption(val label: String, val iconName: String) {
    PERTINENCE("Pertinence", "Star"),
    PLUS_RECENTS("Les plus récents", "Schedule"),
    MIEUX_NOTES("Les mieux notés", "ThumbUp"),
    DUREE_COURTE("Durée : Plus courtes", "Timer"),
    DUREE_LONGUE("Durée : Plus longues", "Hourglass")
}

/**
 * État global immuable représentant l'ensemble des critères de filtrage actifs.
 */
data class FilterState(
    val searchQuery: String = "",
    val selectedCategory: String = "Toutes",
    val selectedTradition: String = "Toutes",
    val selectedFeatures: Set<String> = emptySet(),
    val maxDurationMinutes: Float = 60f, // 0 to 120 minutes
    val maxDistanceKm: Float = 50f,       // 0 to 100 km
    val minRating: Float = 0f,            // 0 to 5 stars
    val selectedDatePeriod: String = "Toutes les dates",
    val sortOption: SortOption = SortOption.PERTINENCE,
    val aiPromptQuery: String = "",
    val isAiFilterActive: Boolean = false,
    val showFavoritesOnly: Boolean = false
) {
    /**
     * Calcule si des filtres personnalisés sont actuellement appliqués.
     */
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
                selectedCategory != "Toutes" ||
                selectedTradition != "Toutes" ||
                selectedFeatures.isNotEmpty() ||
                maxDurationMinutes < 60f ||
                maxDistanceKm < 50f ||
                minRating > 0f ||
                selectedDatePeriod != "Toutes les dates" ||
                sortOption != SortOption.PERTINENCE ||
                isAiFilterActive ||
                showFavoritesOnly

    /**
     * Génère la liste des chips représentant les filtres actifs.
     */
    fun getActiveChips(): List<ActiveFilterChip> {
        val list = mutableListOf<ActiveFilterChip>()

        if (searchQuery.isNotBlank()) {
            list.add(ActiveFilterChip(id = "search", label = "Recherche: \"$searchQuery\"", type = ChipType.SEARCH))
        }
        if (showFavoritesOnly) {
            list.add(ActiveFilterChip(id = "favorites", label = "Favoris ❤️", type = ChipType.FEATURE))
        }
        if (selectedCategory != "Toutes") {
            list.add(ActiveFilterChip(id = "cat_$selectedCategory", label = "Catégorie: $selectedCategory", type = ChipType.CATEGORY))
        }
        if (selectedTradition != "Toutes") {
            list.add(ActiveFilterChip(id = "trad_$selectedTradition", label = "Tradition: $selectedTradition", type = ChipType.TRADITION))
        }
        selectedFeatures.forEach { feature ->
            list.add(ActiveFilterChip(id = "feat_$feature", label = feature, type = ChipType.FEATURE))
        }
        if (maxDurationMinutes < 60f) {
            list.add(ActiveFilterChip(id = "duration", label = "< ${maxDurationMinutes.toInt()} min", type = ChipType.DURATION))
        }
        if (maxDistanceKm < 50f) {
            list.add(ActiveFilterChip(id = "distance", label = "< ${maxDistanceKm.toInt()} km", type = ChipType.DISTANCE))
        }
        if (minRating > 0f) {
            list.add(ActiveFilterChip(id = "rating", label = "★ ${minRating.toInt()}+", type = ChipType.RATING))
        }
        if (selectedDatePeriod != "Toutes les dates") {
            list.add(ActiveFilterChip(id = "date", label = selectedDatePeriod, type = ChipType.DATE))
        }
        if (sortOption != SortOption.PERTINENCE) {
            list.add(ActiveFilterChip(id = "sort", label = "Tri: ${sortOption.label}", type = ChipType.SORT))
        }
        if (isAiFilterActive && aiPromptQuery.isNotBlank()) {
            list.add(ActiveFilterChip(id = "ai", label = "✨ IA: \"$aiPromptQuery\"", type = ChipType.AI))
        }

        return list
    }
}

enum class ChipType {
    SEARCH, CATEGORY, TRADITION, FEATURE, DURATION, DISTANCE, RATING, DATE, SORT, AI
}

data class ActiveFilterChip(
    val id: String,
    val label: String,
    val type: ChipType
)

/**
 * Moteur de filtrage appliquant les critères de FilterState sur une liste de vidéos.
 */
object FilterEngine {
    fun applyFilters(videos: List<Video>, state: FilterState): List<Video> {
        var filtered = videos.filter { video ->
            // Match Search Query
            val query = state.searchQuery.trim()
            val matchesQuery = if (query.isBlank()) true else {
                video.title.contains(query, ignoreCase = true) ||
                video.author.contains(query, ignoreCase = true) ||
                video.category.contains(query, ignoreCase = true) ||
                video.description.contains(query, ignoreCase = true) ||
                video.tags.any { it.contains(query, ignoreCase = true) } ||
                video.traditionId.contains(query, ignoreCase = true) ||
                (video.transcription?.contains(query, ignoreCase = true) == true)
            }

            // Match Category
            val matchesCategory = if (state.selectedCategory == "Toutes") true else {
                video.category.equals(state.selectedCategory, ignoreCase = true)
            }

            // Match Tradition
            val matchesTradition = if (state.selectedTradition == "Toutes") true else {
                video.traditionId.equals(state.selectedTradition, ignoreCase = true) ||
                video.tags.any { it.equals(state.selectedTradition, ignoreCase = true) }
            }

            // Match Duration
            val videoDurationMinutes = parseDurationMinutes(video.duration)
            val matchesDuration = videoDurationMinutes <= state.maxDurationMinutes

            // Match Features (e.g., HD, Populaire, Favoris)
            val matchesFeatures = if (state.selectedFeatures.isEmpty()) true else {
                state.selectedFeatures.all { feature ->
                    when (feature) {
                        "Populaire" -> video.views > 2000
                        "En direct" -> video.type == "live" || video.tags.contains("live")
                        "Court (Shorts)" -> video.type == "short" || videoDurationMinutes <= 3
                        "Sous-titré" -> true
                        "Enseignement" -> video.type == "teaching" || video.category == "Enseignements"
                        "Méditation" -> video.category == "Méditation" || video.tags.contains("meditation")
                        else -> true
                    }
                }
            }

            matchesQuery && matchesCategory && matchesTradition && matchesDuration && matchesFeatures
        }

        // Apply Sorting
        filtered = when (state.sortOption) {
            SortOption.PERTINENCE -> filtered
            SortOption.PLUS_RECENTS -> filtered.sortedByDescending { it.timestamp }
            SortOption.MIEUX_NOTES -> filtered.sortedByDescending { it.views }
            SortOption.DUREE_COURTE -> filtered.sortedBy { parseDurationMinutes(it.duration) }
            SortOption.DUREE_LONGUE -> filtered.sortedByDescending { parseDurationMinutes(it.duration) }
        }

        return filtered
    }

    private fun parseDurationMinutes(durationStr: String): Int {
        return try {
            val parts = durationStr.split(":")
            if (parts.size == 2) {
                val mins = parts[0].toIntOrNull() ?: 0
                mins
            } else if (parts.size == 3) {
                val hours = parts[0].toIntOrNull() ?: 0
                val mins = parts[1].toIntOrNull() ?: 0
                (hours * 60) + mins
            } else {
                15
            }
        } catch (e: Exception) {
            15
        }
    }
}

/**
 * Extension functions to convert between FilterState and SavedFilter.
 */
fun FilterState.toSavedFilter(): SavedFilter {
    return SavedFilter(
        searchQuery = this.searchQuery,
        selectedCategory = this.selectedCategory,
        selectedTradition = this.selectedTradition,
        selectedFeaturesJson = this.selectedFeatures.joinToString(","),
        maxDurationMinutes = this.maxDurationMinutes,
        maxDistanceKm = this.maxDistanceKm,
        minRating = this.minRating,
        selectedDatePeriod = this.selectedDatePeriod,
        sortOptionName = this.sortOption.name,
        aiPromptQuery = this.aiPromptQuery,
        isAiFilterActive = this.isAiFilterActive
    )
}

fun SavedFilter.toFilterState(): FilterState {
    return FilterState(
        searchQuery = this.searchQuery,
        selectedCategory = this.selectedCategory,
        selectedTradition = this.selectedTradition,
        selectedFeatures = if (this.selectedFeaturesJson.isBlank()) emptySet() else this.selectedFeaturesJson.split(",").toSet(),
        maxDurationMinutes = this.maxDurationMinutes,
        maxDistanceKm = this.maxDistanceKm,
        minRating = this.minRating,
        selectedDatePeriod = this.selectedDatePeriod,
        sortOption = try { SortOption.valueOf(this.sortOptionName) } catch (e: Exception) { SortOption.PERTINENCE },
        aiPromptQuery = this.aiPromptQuery,
        isAiFilterActive = this.isAiFilterActive
    )
}

/**
 * Modèle pour une suggestion intelligente de filtres basée sur les tendances.
 */
data class SmartFilterSuggestion(
    val id: String,
    val title: String,
    val description: String,
    val badge: String,
    val iconEmoji: String,
    val filterState: FilterState
)

object SmartSuggestionProvider {
    /**
     * Retourne la liste des suggestions intelligentes basées sur les tendances actuelles.
     */
    fun getTrendingSuggestions(): List<SmartFilterSuggestion> {
        return listOf(
            SmartFilterSuggestion(
                id = "trend_morning_zen",
                title = "Sérénité Matinale",
                description = "Méditations guidées de moins de 15 min populaires ce matin",
                badge = "🔥 Tendance +65%",
                iconEmoji = "🧘",
                filterState = FilterState(
                    selectedCategory = "Méditation",
                    maxDurationMinutes = 15f,
                    sortOption = SortOption.MIEUX_NOTES,
                    aiPromptQuery = "Méditation matinale courte",
                    isAiFilterActive = true
                )
            ),
            SmartFilterSuggestion(
                id = "trend_wisdom_teachings",
                title = "Grands Enseignements",
                description = "Conférences et sagesse les mieux notées par la communauté",
                badge = "⭐ Top Noté",
                iconEmoji = "📖",
                filterState = FilterState(
                    selectedCategory = "Enseignements",
                    selectedFeatures = setOf("Enseignement", "Populaire"),
                    sortOption = SortOption.MIEUX_NOTES,
                    aiPromptQuery = "Grands enseignements populaires",
                    isAiFilterActive = true
                )
            ),
            SmartFilterSuggestion(
                id = "trend_sacred_music",
                title = "Musiques & Chants Sacrés",
                description = "Musiques contemplatives pour la relaxation et la prière",
                badge = "✨ Populaire",
                iconEmoji = "🎵",
                filterState = FilterState(
                    selectedCategory = "Musique Sacrée",
                    sortOption = SortOption.PLUS_RECENTS,
                    aiPromptQuery = "Chants et musiques sacrées",
                    isAiFilterActive = true
                )
            ),
            SmartFilterSuggestion(
                id = "trend_flash_meditation",
                title = "Pause Méditation Flash",
                description = "Séances ultra-courtes (< 10 min) pour vous ressourcer en journée",
                badge = "⚡ Express",
                iconEmoji = "⏱️",
                filterState = FilterState(
                    selectedCategory = "Méditation",
                    maxDurationMinutes = 10f,
                    sortOption = SortOption.DUREE_COURTE,
                    aiPromptQuery = "Méditation flash express",
                    isAiFilterActive = true
                )
            )
        )
    }
}
