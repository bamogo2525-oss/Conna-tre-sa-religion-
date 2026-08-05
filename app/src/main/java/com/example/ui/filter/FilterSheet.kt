package com.example.ui.filter

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SavedFilter
import com.example.data.model.Video

/**
 * Conteneur adaptatif de filtrage complet.
 * - Sur mobile : Modal Bottom Sheet avec poignée de glissement et arrière-plan assombri.
 * - Sur tablette / desktop : Panneau latéral droit (Side Drawer) fluide.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    isVisible: Boolean,
    onDismissRequest: () -> Unit,
    currentFilterState: FilterState,
    allVideos: List<Video>,
    onFilterStateChanged: (FilterState) -> Unit,
    recentFilters: List<SavedFilter>,
    onDeleteRecentFilter: (Int) -> Unit,
    onClearRecentFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600

    var tempFilterState by remember(currentFilterState, isVisible) {
        mutableStateOf(currentFilterState)
    }

    // Dynamic result count matching current tempFilterState
    val filteredVideos = remember(tempFilterState, allVideos) {
        FilterEngine.applyFilters(allVideos, tempFilterState)
    }
    val currentResultCount = filteredVideos.size

    if (isWideScreen) {
        // Tablet / Desktop: Right Side Panel
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
                exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(250)) + fadeOut(animationSpec = tween(250)),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(420.dp)
                        .clickable(enabled = false) {} // Prevent click-through
                        .testTag("filter_side_panel"),
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 16.dp
                ) {
                    FilterContent(
                        filterState = tempFilterState,
                        onStateChange = { tempFilterState = it },
                        resultCount = currentResultCount,
                        recentFilters = recentFilters,
                        onDeleteRecentFilter = onDeleteRecentFilter,
                        onClearRecentFilters = onClearRecentFilters,
                        onReset = { tempFilterState = FilterState() },
                        onApply = {
                            onFilterStateChanged(tempFilterState)
                            onDismissRequest()
                        },
                        onClose = onDismissRequest
                    )
                }
            }
        }
    } else {
        // Mobile: Modal Bottom Sheet
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            scrimColor = Color.Black.copy(alpha = 0.45f),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .width(44.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                )
            },
            modifier = modifier.testTag("filter_bottom_sheet")
        ) {
            FilterContent(
                filterState = tempFilterState,
                onStateChange = { tempFilterState = it },
                resultCount = currentResultCount,
                recentFilters = recentFilters,
                onDeleteRecentFilter = onDeleteRecentFilter,
                onClearRecentFilters = onClearRecentFilters,
                onReset = { tempFilterState = FilterState() },
                onApply = {
                    onFilterStateChanged(tempFilterState)
                    onDismissRequest()
                },
                onClose = onDismissRequest
            )
        }
    }
}

/**
 * Contenu principal du panneau de filtres avec catégories repliables et contrôles interactifs.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FilterContent(
    filterState: FilterState,
    onStateChange: (FilterState) -> Unit,
    resultCount: Int,
    recentFilters: List<SavedFilter>,
    onDeleteRecentFilter: (Int) -> Unit,
    onClearRecentFilters: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onClose: () -> Unit
) {
    val scrollState = rememberScrollState()

    val categories = listOf("Toutes", "Méditation", "Prières", "Enseignements", "Musique Sacrée")
    val traditions = listOf("Toutes", "Bouddhisme", "Christianisme", "Islam", "Hindouisme")
    val featureOptions = listOf(
        "Populaire" to "Vidéos avec une forte audience",
        "En direct" to "Sessions et diffusions en direct",
        "Court (Shorts)" to "Vidéos de moins de 3 minutes",
        "Enseignement" to "Conférences et guides spirituels",
        "Méditation" to "Séances guidées de méditation"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Filtres et recherche",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ResultCounter(count = resultCount)
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_filter_sheet")) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer")
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // AI Filter Assistant Section
            AiFilterAssistant(
                onApplyAiFilters = { aiState ->
                    onStateChange(aiState)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // AI Smart Suggestions Carousel (Trending Filter Presets)
            SmartSuggestionsCarousel(
                onSelectSuggestion = { presetState ->
                    onStateChange(presetState)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Recent Searches & Saved Filters Section (Local Persistence)
            RecentFiltersSection(
                recentFilters = recentFilters,
                onSelectFilter = { recentState ->
                    onStateChange(recentState)
                },
                onDeleteFilter = onDeleteRecentFilter,
                onClearAll = onClearRecentFilters
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Active Chips Row (if any)
            val activeChips = filterState.getActiveChips()
            if (activeChips.isNotEmpty()) {
                Text(
                    text = "Filtres actifs (${activeChips.size}) :",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        activeChips.forEach { chip ->
                            FilterChipItem(
                                label = chip.label,
                                isAiChip = chip.type == ChipType.AI,
                                onRemove = {
                                    val newState = when (chip.type) {
                                        ChipType.SEARCH -> filterState.copy(searchQuery = "")
                                        ChipType.CATEGORY -> filterState.copy(selectedCategory = "Toutes")
                                        ChipType.TRADITION -> filterState.copy(selectedTradition = "Toutes")
                                        ChipType.FEATURE -> {
                                            val featName = chip.id.removePrefix("feat_")
                                            filterState.copy(selectedFeatures = filterState.selectedFeatures - featName)
                                        }
                                        ChipType.DURATION -> filterState.copy(maxDurationMinutes = 60f)
                                        ChipType.DISTANCE -> filterState.copy(maxDistanceKm = 50f)
                                        ChipType.RATING -> filterState.copy(minRating = 0f)
                                        ChipType.DATE -> filterState.copy(selectedDatePeriod = "Toutes les dates")
                                        ChipType.SORT -> filterState.copy(sortOption = SortOption.PERTINENCE)
                                        ChipType.AI -> filterState.copy(isAiFilterActive = false, aiPromptQuery = "")
                                    }
                                    onStateChange(newState)
                                }
                            )
                        }
                    }
                    TextButton(onClick = onReset) {
                        Text("Tout effacer", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 1. Search Filter Section
            FilterSection(
                title = "Recherche par mots-clés",
                subtitle = "Titre, auteur, description ou thème",
                icon = Icons.Default.Search,
                initiallyExpanded = true
            ) {
                FilterSearch(
                    query = filterState.searchQuery,
                    onQueryChange = { onStateChange(filterState.copy(searchQuery = it)) },
                    placeholder = "Rechercher une prière, une méditation..."
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Single Select Category Section
            FilterSection(
                title = "Catégories",
                subtitle = "Sélection unique",
                icon = Icons.Default.Category,
                initiallyExpanded = true
            ) {
                FilterRadioGroup(
                    options = categories,
                    selectedOption = filterState.selectedCategory,
                    onOptionSelected = { onStateChange(filterState.copy(selectedCategory = it)) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3. Single Select Tradition Section
            FilterSection(
                title = "Traditions spirituelles",
                subtitle = "Filtrer par courant ou tradition",
                icon = Icons.Default.SelfImprovement,
                initiallyExpanded = true
            ) {
                FilterRadioGroup(
                    options = traditions,
                    selectedOption = filterState.selectedTradition,
                    onOptionSelected = { onStateChange(filterState.copy(selectedTradition = it)) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. Multi Select Features Section
            FilterSection(
                title = "Caractéristiques & Types",
                subtitle = "Sélection multiple",
                icon = Icons.Default.Checklist,
                initiallyExpanded = false
            ) {
                FilterCheckboxGroup(
                    options = featureOptions,
                    selectedOptions = filterState.selectedFeatures,
                    onOptionToggled = { feature ->
                        val current = filterState.selectedFeatures
                        val updated = if (current.contains(feature)) current - feature else current + feature
                        onStateChange(filterState.copy(selectedFeatures = updated))
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 5. Slider Section (Duration & Distance)
            FilterSection(
                title = "Durée maximum",
                subtitle = "Filtrez selon le temps dont vous disposez",
                icon = Icons.Default.Timer,
                initiallyExpanded = false
            ) {
                FilterSlider(
                    value = filterState.maxDurationMinutes,
                    onValueChange = { onStateChange(filterState.copy(maxDurationMinutes = it)) },
                    valueRange = 5f..120f,
                    unitLabel = "min",
                    valueTransform = { "${it.toInt()} min" }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 6. Rating Filter Section
            FilterSection(
                title = "Note minimale",
                subtitle = "Étoiles d'évaluation des membres",
                icon = Icons.Default.Star,
                initiallyExpanded = false
            ) {
                FilterRating(
                    rating = filterState.minRating,
                    onRatingChange = { onStateChange(filterState.copy(minRating = it)) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 7. Date Selector Section
            FilterSection(
                title = "Date de publication",
                subtitle = "Période de parution",
                icon = Icons.Default.DateRange,
                initiallyExpanded = false
            ) {
                FilterDatePicker(
                    selectedPeriod = filterState.selectedDatePeriod,
                    onPeriodSelected = { onStateChange(filterState.copy(selectedDatePeriod = it)) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 8. Sorting Section
            FilterSection(
                title = "Ordre d'affichage",
                subtitle = "Trier les résultats",
                icon = Icons.Default.Sort,
                initiallyExpanded = false
            ) {
                FilterSortGroup(
                    selectedSort = filterState.sortOption,
                    onSortSelected = { onStateChange(filterState.copy(sortOption = it)) }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Sticky Footer
        FilterFooter(
            resultCount = resultCount,
            onReset = onReset,
            onApply = onApply
        )
    }
}
