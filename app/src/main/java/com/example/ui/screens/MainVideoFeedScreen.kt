@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.media3.common.util.UnstableApi::class
)

package com.example.ui.screens

import android.net.Uri
import kotlin.OptIn
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.firestore.FirestoreService
import com.example.data.model.Video
import com.example.ui.components.ShimmerVideoFeed
import com.example.ui.components.SocialShareSheet
import com.example.ui.components.VideoFeedFetchingProgressBar
import com.example.ui.components.shareVideoToApps
import com.example.ui.MainViewModel
import com.example.ui.filter.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import coil.compose.AsyncImage

val SAMPLE_SPIRITUAL_VIDEOS = listOf(
    Video(
        id = "firestore_v1",
        title = "Méditation Guidée sur la Sérénité & la Paix Intérieure",
        author = "Maître Chen",
        duration = "12:45",
        traditionId = "buddhism",
        views = 3420,
        thumbnail = "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800",
        type = "teaching",
        category = "Méditation",
        timestamp = System.currentTimeMillis() - 3600000,
        videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
        description = "Une séance d'apaisement de l'esprit pour retrouver l'équilibre spirituel et la clarté intérieure.",
        tags = listOf("Méditation", "Sérénité", "Paix")
    ),
    Video(
        id = "firestore_v2",
        title = "Les Paroles de Sagesse Soufie : L'Amour Divin",
        author = "Imam Ahmed",
        duration = "15:20",
        traditionId = "islam",
        views = 5890,
        thumbnail = "https://images.unsplash.com/photo-1519817650390-64a93db51149?w=800",
        type = "teaching",
        category = "Sagesse",
        timestamp = System.currentTimeMillis() - 7200000,
        videoUrl = "https://www.w3schools.com/html/movie.mp4",
        description = "Réflexion spirituelle sur la poésie soufie et la quête de l'unité divine au quotidien.",
        tags = listOf("Soufisme", "Sagesse", "Amour")
    ),
    Video(
        id = "firestore_v3",
        title = "Enseignement : La Grâce et l'Espérance dans l'Épreuve",
        author = "Pasteur Marc",
        duration = "18:10",
        traditionId = "christian",
        views = 8400,
        thumbnail = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800",
        type = "teaching",
        category = "Enseignement",
        timestamp = System.currentTimeMillis() - 14400000,
        videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
        description = "Un message d'encouragement axé sur la foi résiliente et le pardon inconditionnel.",
        tags = listOf("Foi", "Espérance", "Grâce")
    ),
    Video(
        id = "firestore_v4",
        title = "L'Alliance et la Lumière du Cœur : Étude Biblique",
        author = "Rabbin David",
        duration = "22:15",
        traditionId = "judaism",
        views = 2150,
        thumbnail = "https://images.unsplash.com/photo-1499209974431-9dddcece7f88?w=800",
        type = "teaching",
        category = "Prière",
        timestamp = System.currentTimeMillis() - 28800000,
        videoUrl = "https://www.w3schools.com/html/movie.mp4",
        description = "Explication approfondie des textes sacrés et des rituels apportant la lumière dans le foyer.",
        tags = listOf("Texte Sacré", "Sagesse", "Lumière")
    )
)

@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun MainVideoFeedScreen(
    viewModel: MainViewModel,
    onVideoClick: (String) -> Unit,
    onAIGuideClick: () -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateToDialogue: () -> Unit = {},
    onNavigateToShorts: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val firestoreService = remember { FirestoreService() }

    var firestoreVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var filterState by remember { mutableStateOf(FilterState()) }
    var isFilterSheetVisible by remember { mutableStateOf(false) }
    var currentlyPlayingVideoId by remember { mutableStateOf<String?>(null) }

    val shortsFromVm by viewModel.shorts.collectAsStateWithLifecycle()
    val allShorts = remember(shortsFromVm, firestoreVideos) {
        val firestoreShorts = firestoreVideos.filter { it.isShort || it.type == "shorts" || it.category == Video.CATEGORY_SHORTS }
        val combined = (shortsFromVm + firestoreShorts).distinctBy { it.id }
        if (combined.isNotEmpty()) combined else SAMPLE_HOME_SHORTS
    }

    // Observe videos from Firestore with fallback to sample data
    LaunchedEffect(Unit) {
        // Chargement immédiat des vidéos locales/exemples pour éviter le blocage
        firestoreVideos = SAMPLE_SPIRITUAL_VIDEOS
        isLoading = false
        try {
            // Tenter d'observer les vidéos de manière réactive en tâche de fond
            firestoreService.observeVideos().collectLatest { fetched ->
                if (fetched.isNotEmpty()) {
                    firestoreVideos = fetched
                }
            }
        } catch (e: Exception) {
            // Pas d'erreur si la récupération à distance échoue, l'app utilise le mode hors-ligne
        }
    }

    // Refresh function
    val refreshVideos = {
        scope.launch {
            isLoading = true
            val direct = firestoreService.fetchVideos()
            if (direct.isNotEmpty()) {
                firestoreVideos = direct
                snackbarHostState.showSnackbar("Vidéos actualisées (${direct.size})")
            } else {
                firestoreVideos = SAMPLE_SPIRITUAL_VIDEOS
                snackbarHostState.showSnackbar("Mode local : Vidéos spirituelles chargées")
            }
            isLoading = false
        }
    }

    val favoriteVideos by viewModel.favoriteVideos.collectAsStateWithLifecycle()
    val favoriteVideoIds = remember(favoriteVideos) { favoriteVideos.map { it.videoId }.toSet() }

    // Filter videos using FilterEngine
    val displayedVideos = remember(firestoreVideos, filterState, favoriteVideoIds) {
        val baseFiltered = FilterEngine.applyFilters(firestoreVideos, filterState)
        if (filterState.showFavoritesOnly) {
            baseFiltered.filter { it.id in favoriteVideoIds }
        } else {
            baseFiltered
        }
    }

    val categories = listOf("Toutes", "Méditation", "Prières", "Enseignements", "Musique Sacrée")

    // Filter Sheet Dialog/Drawer
    val recentFilters by viewModel.recentFilters.collectAsStateWithLifecycle()

    FilterSheet(
        isVisible = isFilterSheetVisible,
        onDismissRequest = { isFilterSheetVisible = false },
        currentFilterState = filterState,
        allVideos = firestoreVideos,
        onFilterStateChanged = { 
            filterState = it
            if (it.hasActiveFilters) {
                viewModel.saveFilter(it)
            }
        },
        recentFilters = recentFilters,
        onDeleteRecentFilter = { viewModel.deleteSavedFilter(it) },
        onClearRecentFilters = { viewModel.clearRecentFilters() }
    )

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var selectedFeedTab by remember { mutableStateOf(0) } // 0 = Vidéos, 1 = Shorts

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    )
                )
            )
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.animateContentSize()
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 4.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Sentiers",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onBackground,
                                letterSpacing = (-1).sp
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { 
                                scope.launch {
                                    // Simple local refresh simulation or trigger viewModel refresh
                                    firestoreVideos = SAMPLE_SPIRITUAL_VIDEOS.shuffled()
                                }
                            },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), CircleShape)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Actualiser",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onNavigateToStudio,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoCall,
                                contentDescription = "Créer vidéo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
                    )
                )
                TabRow(
                    selectedTabIndex = selectedFeedTab,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        if (selectedFeedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedFeedTab]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    divider = {}
                ) {
                    Tab(
                        selected = selectedFeedTab == 0,
                        onClick = { selectedFeedTab = 0 },
                        text = { Text("Vidéos", fontWeight = if (selectedFeedTab == 0) FontWeight.Bold else FontWeight.Normal) }
                    )
                    Tab(
                        selected = selectedFeedTab == 1,
                        onClick = { selectedFeedTab = 1 },
                        text = { Text("Shorts", fontWeight = if (selectedFeedTab == 1) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAIGuideClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text(stringResource(R.string.ai_guide), fontWeight = FontWeight.Bold)
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        val traditionsList = listOf(
            "Toutes" to "🕊 Toutes",
            "christian" to "✝ Christianisme",
            "islam" to "☪ Islam",
            "judaism" to "✡ Judaïsme",
            "buddhism" to "☸ Bouddhisme",
            "hinduism" to "🕉 Hindouisme",
            "interfaith" to "🌐 Interreligieux"
        )
        val themesList = listOf("Toutes", "Méditation", "Prières", "Enseignements", "Sagesse", "Musique Sacrée")
        val activeChips = filterState.getActiveChips()
        val lazyListState = rememberLazyListState()

        // Auto inline playback preview when scrolling through videos
        LaunchedEffect(lazyListState, displayedVideos) {
            snapshotFlow { lazyListState.firstVisibleItemIndex }
                .collect { index ->
                    if (displayedVideos.isNotEmpty()) {
                        val headerOffset = 6
                        val targetIndex = (index - headerOffset).coerceIn(0, displayedVideos.lastIndex)
                        currentlyPlayingVideoId = displayedVideos[targetIndex].id
                    }
                }
        }

        if (selectedFeedTab == 0) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
            // Filter Bar with Search & Filter Trigger Button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterSearch(
                        query = filterState.searchQuery,
                        onQueryChange = { filterState = filterState.copy(searchQuery = it) },
                        placeholder = "Mots-clés, thèmes, créateurs...",
                        onAiClick = { isFilterSheetVisible = true },
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    val activeCount = filterState.getActiveChips().size
                    BadgeBox(
                        count = activeCount,
                        onClick = { isFilterSheetVisible = true }
                    )
                }
            }

            item {
                TraditionFilterBar(
                    traditions = traditionsList.map { (id, name) -> Tradition(id, name) },
                    selectedTradition = filterState.selectedTradition ?: "Toutes",
                    onTraditionSelected = { traditionId ->
                        filterState = filterState.copy(selectedTradition = traditionId)
                    }
                )
            }

            // Quick suggestions row (mots-clés, thèmes, créateurs)
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        Text(
                            text = "Suggestions :",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier
                                .padding(start = 16.dp, end = 4.dp, top = 8.dp)
                        )
                    }
                    val suggestions = listOf(
                        "Sérénité", "Maître Chen", "Méditation", "Imam Ahmed", "Sagesse", "Pasteur Marc", "Paix", "Rabbin David", "Prières"
                    )
                    items(suggestions) { text ->
                        val isSelected = filterState.searchQuery.equals(text, ignoreCase = true)
                        SuggestionChip(
                            onClick = {
                                filterState = if (isSelected) {
                                    filterState.copy(searchQuery = "")
                                } else {
                                    filterState.copy(searchQuery = text)
                                }
                            },
                            label = {
                                Text(
                                    text = text,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                labelColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            ),
                            border = if (isSelected) {
                                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            } else null,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Results count and active chips row
            if (activeChips.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${displayedVideos.size} résultats",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = { filterState = FilterState() },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Réinitialiser tout", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        items(activeChips) { chip ->
                            FilterChipItem(
                                label = chip.label,
                                isAiChip = chip.type == ChipType.AI,
                                onRemove = {
                                    val newState = when (chip.type) {
                                        ChipType.SEARCH -> filterState.copy(searchQuery = "")
                                        ChipType.CATEGORY -> filterState.copy(selectedCategory = "Toutes")
                                        ChipType.TRADITION -> filterState.copy(selectedTradition = "Toutes")
                                        ChipType.FEATURE -> {
                                            if (chip.id == "favorites") {
                                                filterState.copy(showFavoritesOnly = false)
                                            } else {
                                                val featName = chip.id.removePrefix("feat_")
                                                filterState.copy(selectedFeatures = filterState.selectedFeatures - featName)
                                            }
                                        }
                                        ChipType.DURATION -> filterState.copy(maxDurationMinutes = 60f)
                                        ChipType.DISTANCE -> filterState.copy(maxDistanceKm = 50f)
                                        ChipType.RATING -> filterState.copy(minRating = 0f)
                                        ChipType.DATE -> filterState.copy(selectedDatePeriod = "Toutes les dates")
                                        ChipType.SORT -> filterState.copy(sortOption = SortOption.PERTINENCE)
                                        ChipType.AI -> filterState.copy(isAiFilterActive = false, aiPromptQuery = "")
                                    }
                                    filterState = newState
                                }
                            )
                        }
                    }
                }
            }

            // Quick Interreligious & Spiritual Category Toggles Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    items(traditionsList) { (tradId, tradLabel) ->
                        val isSelected = if (tradId == "Toutes") filterState.selectedTradition == "Toutes" else filterState.selectedTradition == tradId
                        Surface(
                            onClick = {
                                filterState = filterState.copy(
                                    selectedTradition = if (isSelected && tradId != "Toutes") "Toutes" else tradId
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                        ) {
                            Text(
                                text = tradLabel,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    item {
                        val isFavoritesSelected = filterState.showFavoritesOnly
                        Surface(
                            onClick = {
                                filterState = filterState.copy(
                                    showFavoritesOnly = !isFavoritesSelected
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isFavoritesSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            contentColor = if (isFavoritesSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            border = if (isFavoritesSelected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFavoritesSelected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFavoritesSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Favoris",
                                    fontSize = 11.sp,
                                    fontWeight = if (isFavoritesSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    items(themesList) { theme ->
                        val isSelected = filterState.selectedCategory == theme
                        Surface(
                            onClick = {
                                filterState = filterState.copy(
                                    selectedCategory = if (isSelected && theme != "Toutes") "Toutes" else theme
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = theme,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            item {
                HeroBannerSection()
            }

            item {
                HomeShortsShelf(
                    shorts = allShorts,
                    onShortClick = { onNavigateToShorts() },
                    onSeeAllClick = { onNavigateToShorts() }
                )
            }

            if (isLoading) {
                item {
                    ShimmerVideoFeed(
                        cardCount = 3,
                        showProgressBar = true
                    )
                }
            } else if (displayedVideos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Aucune vidéo trouvée",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Essayez de modifier vos filtres ou effectuez une recherche différente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(displayedVideos, key = { it.id }) { video ->
                    val isFav = favoriteVideoIds.contains(video.id)
                    Box(modifier = Modifier.animateItem()) {
                        Media3FeedVideoCard(
                            video = video,
                            isPlaying = currentlyPlayingVideoId == video.id,
                            isFavorite = isFav,
                            onToggleFavorite = {
                                viewModel.toggleFavoriteVideo(video.id)
                                scope.launch {
                                    if (isFav) {
                                        snackbarHostState.showSnackbar("Retiré des favoris")
                                    } else {
                                        snackbarHostState.showSnackbar("Ajouté aux favoris ❤️")
                                    }
                                }
                            },
                            onTogglePlay = {
                                currentlyPlayingVideoId = if (currentlyPlayingVideoId == video.id) null else video.id
                            },
                            onCardClick = { onVideoClick(video.id) },
                            onShare = {
                                val sendIntent = android.content.Intent().apply {
                                    action = android.content.Intent.ACTION_SEND
                                    putExtra(android.content.Intent.EXTRA_TEXT, "Regardez cette vidéo spirituelle : ${video.title} par ${video.author}")
                                    type = "text/plain"
                                }
                                val shareIntent = android.content.Intent.createChooser(sendIntent, null)
                                context.startActivity(shareIntent)
                            },
                            onReport = {
                                viewModel.reportVideo(video.id)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Vidéo signalée pour examen")
                                }
                            }
                        )
                    }
                }
            } // ends the isLoading else block
        } // ends LazyColumn

        } else {
            // Shorts Feed Tab
            ShortsScreen(
                viewModel = viewModel,
                onNavigateToLive = {},
                onNavigateToCapture = onNavigateToStudio
            )
        }
    }
}


@Composable
fun HeroBannerSection() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .shadow(12.dp, RoundedCornerShape(32.dp))
            .clip(RoundedCornerShape(32.dp))
    ) {
        AsyncImage(
            model = R.drawable.sentiers_hero_spirituality_1785870348329,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.9f)
                        ),
                        startY = 150f
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(24.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Text(
                    text = "À LA UNE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = "Suivez votre Sentier",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Une exploration infinie des sagesses universelles",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                lineHeight = 20.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun Media3FeedVideoCard(
    video: Video,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onTogglePlay: () -> Unit,
    onCardClick: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit
) {
    val context = LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var isLiked by remember { mutableStateOf(false) }
    var likesCount by remember { mutableIntStateOf(video.views / 10 + 12) }
    var isMuted by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }

    // Media3 ExoPlayer setup for stream playing
    val rawVideoUrl = remember(video) {
        if (video.videoUrl.isNotBlank() && !video.videoUrl.contains("commondatastorage.googleapis.com")) video.videoUrl
        else "https://www.w3schools.com/html/mov_bbb.mp4"
    }

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(isPlaying, rawVideoUrl) {
        if (isPlaying) {
            val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
                .setUserAgent("Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Mobile Safari/537.36")
                .setAllowCrossProtocolRedirects(true)
            val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
                .setDataSourceFactory(httpDataSourceFactory)

            val player = ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .build().apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    setMediaItem(MediaItem.fromUri(Uri.parse(rawVideoUrl)))
                    volume = if (isMuted) 0f else 1f
                    addListener(object : Player.Listener {
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            setMediaItem(MediaItem.fromUri(Uri.parse("https://www.w3schools.com/html/mov_bbb.mp4")))
                            prepare()
                            playWhenReady = true
                        }
                    })
                    prepare()
                    playWhenReady = true
                }
            exoPlayer = player
            onDispose {
                player.release()
                exoPlayer = null
            }
        } else {
            onDispose {
                exoPlayer?.release()
                exoPlayer = null
            }
        }
    }

    // React to volume changes
    LaunchedEffect(isMuted, exoPlayer) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp, vertical = 6.dp)
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        shape = RoundedCornerShape(0.dp),
        border = null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            // Media3 ExoPlayer / Thumbnail Container (16:9 Aspect Ratio)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
                    .clickable { 
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onCardClick() 
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    if (video.thumbnail.isNotBlank()) {
                        AsyncImage(
                            model = video.thumbnail,
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                            Color(0xFF0F111A)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }
                }

                // Top-Right Badges (Subtitles CC + Mute/Unmute)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "CC",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }

                    if (isPlaying) {
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier
                                .size(30.dp)
                                .background(Color.Black.copy(alpha = 0.75f), CircleShape)
                        ) {
                            Icon(
                                if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = "Volume",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Bottom-Right Duration Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = video.duration.ifBlank { "12:45" },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // YouTube-style Info Row below thumbnail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Author Avatar
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = video.author.take(1).uppercase().ifBlank { "S" },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Title & Details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "${video.author.ifBlank { "Guide Spirituel" }} • ${video.views} vues • il y a 3 jours",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 3-Dots Menu Button
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris") },
                            onClick = {
                                onToggleFavorite()
                                showMenu = false
                            },
                            leadingIcon = {
                                Icon(
                                    if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (isFavorite) Color.Red else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Partager") },
                            onClick = {
                                showShareSheet = true
                                showMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Signaler") },
                            onClick = {
                                onReport()
                                showMenu = false
                            },
                            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) }
                        )
                    }
                }
            }

            // Barre d'actions sociales rapides sous la vidéo (J'aime, Favori, Partager)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Like Button
                    IconButton(
                        onClick = {
                            isLiked = !isLiked
                            likesCount += if (isLiked) 1 else -1
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "J'aime",
                            tint = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "$likesCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    // Bookmark / Favori Button
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Favori",
                            tint = if (isFavorite) Color(0xFFD4A24C) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Bouton Partager Social Direct
                Surface(
                    onClick = { showShareSheet = true },
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFD4A24C).copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD4A24C).copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Partager",
                            tint = Color(0xFFD4A24C),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Partager",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD4A24C)
                        )
                    }
                }
            }

            if (showShareSheet) {
                SocialShareSheet(
                    video = video,
                    onDismiss = { showShareSheet = false }
                )
            }
        }
    }
}

@Composable
fun DialogueInterreligieuxCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A28)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD4A24C).copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFFD4A24C).copy(alpha = 0.1f), Color(0xFFD4A24C).copy(alpha = 0.2f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Forum,
                    contentDescription = null,
                    tint = Color(0xFFD4A24C),
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dialogue Interreligieux",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Échanges encadrés entre traditions",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFD4A24C).copy(alpha = 0.5f)
            )
        }
    }
}

data class Tradition(val id: String, val name: String)

@Composable
fun TraditionFilterBar(
    traditions: List<Tradition>,
    selectedTradition: String,
    onTraditionSelected: (String) -> Unit
) {
    val isSpecificReligionSelected = selectedTradition.isNotBlank() && selectedTradition != "Toutes"

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        if (isSpecificReligionSelected) {
            // Lorsque l'utilisateur choisit sa religion, la barre des différentes religions disparaît 
            // et est remplacée par un badge de la tradition active avec un bouton pour la réinitialiser.
            val selectedObj = traditions.find { it.id == selectedTradition }
            val labelName = selectedObj?.name?.substringAfter(" ") ?: selectedTradition.uppercase()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color(0xFF2F8B7C),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tradition : $labelName",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                TextButton(
                    onClick = { onTraditionSelected("Toutes") }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Réafficher les religions",
                            tint = Color(0xFFD4A24C),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Toutes les religions",
                            color = Color(0xFFD4A24C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Barre horizontale affichant l'ensemble des différentes religions
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = { onTraditionSelected("Toutes") },
                        label = { Text("Tous", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFD4A24C),
                            selectedLabelColor = Color(0xFF0F111A)
                        )
                    )
                }
                items(traditions.filter { it.id != "Toutes" }) { tradition ->
                    FilterChip(
                        selected = false,
                        onClick = { onTraditionSelected(tradition.id) },
                        label = { Text(tradition.name.substringAfter(" ")) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF161821),
                            labelColor = Color(0xFFE5E7EB)
                        )
                    )
                }
            }
        }
    }
}

val SAMPLE_HOME_SHORTS = listOf(
    Video("s1", "Prière matinale de sérénité", "Sœur Marie", "00:60", "christian", 15200, "https://images.unsplash.com/photo-1544717305-2782549b5136?w=600", "shorts", Video.CATEGORY_SHORTS, isShort = true),
    Video("s2", "Appel à la prière & Paix", "Muezzin Ahmed", "00:45", "islam", 28400, "https://images.unsplash.com/photo-1519817650390-64a93db51149?w=600", "shorts", Video.CATEGORY_SHORTS, isShort = true),
    Video("s3", "Son de Cloche Zen", "Maître Tenzin", "00:30", "buddhism", 9800, "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=600", "shorts", Video.CATEGORY_SHORTS, isShort = true),
    Video("s4", "Verset du Jour & Sagesse", "Pasteur Marc", "00:55", "christian", 31200, "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=600", "shorts", Video.CATEGORY_SHORTS, isShort = true),
    Video("s5", "Méditation 1 min du Cœur", "Rabbin David", "00:40", "judaism", 12500, "https://images.unsplash.com/photo-1499209974431-9dddcece7f88?w=600", "shorts", Video.CATEGORY_SHORTS, isShort = true)
)

@Composable
fun HomeShortsShelf(
    shorts: List<Video>,
    onShortClick: (Video) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFF0000), // YouTube Shorts Red
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Shorts",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            TextButton(
                onClick = onSeeAllClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Tout voir",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Horizontal Carousel of Vertical Shorts Cards
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(shorts, key = { it.id }) { shortVideo ->
                HomeShortCard(
                    video = shortVideo,
                    onClick = { onShortClick(shortVideo) }
                )
            }
        }
    }
}

@Composable
fun HomeShortCard(
    video: Video,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .width(140.dp)
            .height(230.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Thumbnail Image
            AsyncImage(
                model = video.thumbnail.ifEmpty { "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=600" },
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.2f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.9f)
                            )
                        )
                    )
            )

            // Badge "Nouveau"
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFFF0000),
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopStart)
            ) {
                Text(
                    text = "Nouveau",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // More Options Icon
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Options",
                tint = Color.White,
                modifier = Modifier
                    .padding(6.dp)
                    .align(Alignment.TopEnd)
                    .size(20.dp)
            )

            // Bottom Content
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = if (video.views > 0) "${video.views} vues" else "12k vues",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
