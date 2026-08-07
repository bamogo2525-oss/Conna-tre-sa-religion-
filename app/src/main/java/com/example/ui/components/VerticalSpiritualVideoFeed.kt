@file:OptIn(
    androidx.media3.common.util.UnstableApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.example.ui.components

import android.net.Uri
import kotlin.OptIn
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.Comment
import com.example.data.model.Video
import com.example.ui.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Composant de flux vidéo vertical pour contenus spirituels basé sur Media3 ExoPlayer.
 * Permet de faire défiler les enseignements, méditations, prières et témoignages en plein écran.
 */
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun VerticalSpiritualVideoFeed(
    videos: List<Video>,
    modifier: Modifier = Modifier,
    initialIndex: Int = 0,
    viewModel: MainViewModel? = null,
    isLoading: Boolean = false,
    onNavigateToLive: (() -> Unit)? = null,
    onNavigateToCapture: (() -> Unit)? = null,
    onVideoClick: ((Video) -> Unit)? = null,
    onShareClick: ((Video) -> Unit)? = null
) {
    if (isLoading || videos.isEmpty()) {
        ShimmerVerticalSpiritualVideoFeed(
            modifier = modifier,
            loadingText = "Chargement des vidéos spirituelles depuis la base de données..."
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(1) } // 0: Abonnements, 1: Pour vous
    var selectedCategoryFilter by remember { mutableStateOf("Toutes") }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }

    val categories = listOf("Toutes", "Méditation", "Prières", "Enseignements", "Sagesse", "Témoignages")

    // Filter videos by category and search query in real time
    val filteredVideos = remember(videos, selectedCategoryFilter, searchQuery) {
        videos.filter { video ->
            val matchesCategory = when (selectedCategoryFilter) {
                "Toutes" -> true
                "Méditation" -> video.title.contains("Méditation", ignoreCase = true) || video.category.contains("Méditation", ignoreCase = true)
                "Prières" -> video.title.contains("Prière", ignoreCase = true) || video.category.contains("Prière", ignoreCase = true)
                "Enseignements" -> video.title.contains("Enseignement", ignoreCase = true) || video.category.contains("Enseignement", ignoreCase = true)
                "Sagesse" -> video.title.contains("Sagesse", ignoreCase = true) || video.category.contains("Sagesse", ignoreCase = true)
                "Témoignages" -> video.title.contains("Témoignage", ignoreCase = true) || video.category.contains("Témoignage", ignoreCase = true)
                else -> video.category.equals(selectedCategoryFilter, ignoreCase = true)
            }
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                video.title.contains(searchQuery, ignoreCase = true) ||
                video.author.contains(searchQuery, ignoreCase = true) ||
                video.traditionId.contains(searchQuery, ignoreCase = true) ||
                video.category.contains(searchQuery, ignoreCase = true)
            }
            matchesCategory && matchesSearch
        }
    }

    val effectiveVideos = if (filteredVideos.isNotEmpty()) filteredVideos else videos

    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (effectiveVideos.size - 1).coerceAtLeast(0)),
        pageCount = { effectiveVideos.size }
    )

    val haptic = LocalHapticFeedback.current
    LaunchedEffect(pagerState.currentPage) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val context = LocalContext.current
    var shareSheetVideo by remember { mutableStateOf<Video?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("vertical_spiritual_video_feed")
    ) {
        // Flux vertical avec VerticalPager Media3 ExoPlayer et transitions fluides
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val isCurrentPage = pagerState.currentPage == page
            val currentVideo = effectiveVideos.getOrNull(page) ?: videos[0]

            // Calcul du décalage de page pour les transitions fluides (Scale + Alpha)
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).let { kotlin.math.abs(it) }
            val scale = 0.90f + (1f - 0.90f) * (1f - pageOffset.coerceIn(0f, 1f))
            val alpha = 0.65f + (1f - 0.65f) * (1f - pageOffset.coerceIn(0f, 1f))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
            ) {
                SpiritualVideoPage(
                    video = currentVideo,
                    isActive = isCurrentPage,
                    viewModel = viewModel,
                    onVideoClick = { onVideoClick?.invoke(currentVideo) },
                    onShareClick = { 
                        if (onShareClick != null) {
                            onShareClick.invoke(currentVideo)
                        } else {
                            shareSheetVideo = currentVideo
                        }
                    }
                )
            }
        }

        if (shareSheetVideo != null) {
            SocialShareSheet(
                video = shareSheetVideo!!,
                onDismiss = { shareSheetVideo = null }
            )
        }

        // Header Overlay Supérieur (Tabs & Filtres & Barre de recherche)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp)
        ) {
            // Ligne principale de navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bouton Live
                IconButton(
                    onClick = { onNavigateToLive?.invoke() },
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = "Direct Spirituel",
                        tint = Color.Red
                    )
                }

                if (!isSearchExpanded) {
                    // Onglets "Abonnements" et "Pour vous"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Abonnements",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selectedTab == 0) Color.White else Color.White.copy(alpha = 0.6f),
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .clickable { selectedTab = 0 }
                                .padding(vertical = 4.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.5f))
                        )

                        Text(
                            text = "Pour vous",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selectedTab == 1) Color.White else Color.White.copy(alpha = 0.6f),
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .clickable { selectedTab = 1 }
                                .padding(vertical = 4.dp)
                        )
                    }
                } else {
                    // Champ de recherche en temps réel quand étendu
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD4A24C).copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = Color(0xFFD4A24C),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            androidx.compose.foundation.text.BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = Color.White,
                                    fontSize = 14.sp
                                ),
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Rechercher thèmes, traditions, auteurs...",
                                            color = Color.White.copy(alpha = 0.6f),
                                            fontSize = 13.sp
                                        )
                                    }
                                    innerTextField()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Effacer",
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Bouton Bascule Recherche
                    IconButton(
                        onClick = {
                            isSearchExpanded = !isSearchExpanded
                            if (!isSearchExpanded) searchQuery = ""
                        },
                        modifier = Modifier
                            .background(if (isSearchExpanded) Color(0xFFD4A24C) else Color.Black.copy(alpha = 0.4f), CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Rechercher",
                            tint = if (isSearchExpanded) Color.Black else Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Bouton Caméra / Créer Short
                    IconButton(
                        onClick = { onNavigateToCapture?.invoke() },
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Créer un Short",
                            tint = Color.White
                        )
                    }
                }
            }

            // Barre de filtres par catégories spirituelles
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                items(categories) { cat ->
                    val isSelected = selectedCategoryFilter == cat
                    Surface(
                        onClick = { selectedCategoryFilter = cat },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.5f),
                        contentColor = Color.White,
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Composant représentant une vidéo individuelle dans le flux vertical avec Media3 ExoPlayer.
 */
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun SpiritualVideoPage(
    video: Video,
    isActive: Boolean,
    viewModel: MainViewModel? = null,
    onVideoClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var isSubscribed by remember { mutableStateOf(false) }
    var isLiked by remember { mutableStateOf(false) }
    var likesCount by remember { mutableIntStateOf(video.views / 8 + 42) }
    val isBookmarked by remember(viewModel, video.id) {
        derivedStateOf {
            viewModel?.favoriteVideos?.value?.any { it.videoId == video.id } == true
        }
    }
    
    var showLikeHeartAnim by remember { mutableStateOf(false) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showAiInsightSheet by remember { mutableStateOf(false) }
    var showVerseBox by remember { mutableStateOf(false) }

    // Position du lecteur Media3 ExoPlayer
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    // Instance Media3 ExoPlayer gérée de manière isolée
    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    val sampleStreamUrl = remember(video) {
        if (video.videoUrl.isNotBlank() && !video.videoUrl.contains("commondatastorage.googleapis.com")) video.videoUrl
        else "https://www.w3schools.com/html/mov_bbb.mp4"
    }

    // Gestion du cycle de vie ExoPlayer par vidéo active
    DisposableEffect(isActive, sampleStreamUrl) {
        if (isActive) {
            val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
                .setUserAgent("Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Mobile Safari/537.36")
                .setAllowCrossProtocolRedirects(true)
            val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
                .setDataSourceFactory(httpDataSourceFactory)

            val player = ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .build().apply {
                    setMediaItem(MediaItem.fromUri(Uri.parse(sampleStreamUrl)))
                    repeatMode = Player.REPEAT_MODE_ONE
                    volume = if (isMuted) 0f else 1f
                    playbackParameters = androidx.media3.common.PlaybackParameters(playbackSpeed)
                    prepare()
                    playWhenReady = isPlaying
                }

            // Écouteur de position
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        durationMs = player.duration.coerceAtLeast(0L)
                    }
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    val fallbackUrl = "https://www.w3schools.com/html/movie.mp4"
                    player.setMediaItem(MediaItem.fromUri(Uri.parse(fallbackUrl)))
                    player.prepare()
                    player.playWhenReady = isPlaying
                }
            }
            player.addListener(listener)
            exoPlayer = player

            onDispose {
                player.removeListener(listener)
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

    // Mettre à jour l'état play/pause de Media3 ExoPlayer
    LaunchedEffect(isPlaying, exoPlayer) {
        exoPlayer?.let { player ->
            if (isPlaying) {
                player.playWhenReady = true
                player.play()
            } else {
                player.pause()
            }
        }
    }

    // Mise à jour de la vitesse de lecture (ex: 2.0x au maintien prolongé)
    LaunchedEffect(playbackSpeed, exoPlayer) {
        exoPlayer?.playbackParameters = androidx.media3.common.PlaybackParameters(playbackSpeed)
    }

    // Mise à jour du volume
    LaunchedEffect(isMuted, exoPlayer) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    // Timer de mise à jour de la barre de progression
    LaunchedEffect(isActive, isPlaying, exoPlayer) {
        while (isActive && isPlaying) {
            exoPlayer?.let { player ->
                currentPositionMs = player.currentPosition.coerceAtLeast(0L)
                if (player.duration > 0) durationMs = player.duration
            }
            delay(300)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { isPlaying = !isPlaying },
                    onDoubleTap = {
                        if (!isLiked) {
                            isLiked = true
                            likesCount++
                        }
                        showLikeHeartAnim = true
                        scope.launch {
                            delay(900)
                            showLikeHeartAnim = false
                        }
                    },
                    onLongPress = { playbackSpeed = 2f },
                    onPress = {
                        tryAwaitRelease()
                        playbackSpeed = 1f
                    }
                )
            }
    ) {
        // Media3 PlayerView en arrière-plan
        if (isActive && exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Image de garde / Placeholder sombre
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.DarkGray),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
            }
        }

        // Overlay d'ombrage en dégradé pour la lisibilité du texte
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.4f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        ),
                        startY = 0f,
                        endY = 2200f
                    )
                )
        )

        // Animation de cœur géant lors du double-tap
        AnimatedVisibility(
            visible = showLikeHeartAnim,
            enter = scaleIn(initialScale = 0.3f) + fadeIn(),
            exit = scaleOut(targetScale = 1.2f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = Color.Red.copy(alpha = 0.9f),
                modifier = Modifier.size(130.dp)
            )
        }

        // Indicateur de lecture accélérée (2.0x)
        if (playbackSpeed > 1f) {
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 110.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Vitesse 2.0x",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Icône Pause centrale si en pause
        if (!isPlaying) {
            IconButton(
                onClick = { isPlaying = true },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Reprendre",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        // Contrôle du son Mute / Unmute en haut à droite
        IconButton(
            onClick = { isMuted = !isMuted },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 110.dp, end = 16.dp)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                .size(38.dp)
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                contentDescription = "Activer ou désactiver le son",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        // Barre d'actions verticales à droite (Like, Commentaires, Éclairage IA, Bookmark, Partage)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 80.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // J'aime
            SpiritualActionButton(
                icon = if (isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                label = "$likesCount",
                tint = if (isLiked) Color.Red else Color.White,
                onClick = {
                    isLiked = !isLiked
                    likesCount += if (isLiked) 1 else -1
                }
            )

            // Commentaires
            SpiritualActionButton(
                icon = Icons.Default.ChatBubbleOutline,
                label = "${likesCount / 4 + 5}",
                onClick = { showCommentsSheet = true }
            )

            // Éclairage Spirituel IA (Gemini Insight)
            SpiritualActionButton(
                icon = Icons.Default.AutoAwesome,
                label = "IA Sagesse",
                tint = Color(0xFFFFD700), // Or spirituel
                isSpecial = true,
                onClick = { showAiInsightSheet = true }
            )

            // Favori / Enregistrer
            SpiritualActionButton(
                icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                label = "Sauver",
                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else Color.White,
                onClick = { viewModel?.toggleFavoriteVideo(video.id) }
            )

            // Partager
            SpiritualActionButton(
                icon = Icons.Default.Share,
                label = "Partager",
                onClick = onShareClick
            )

            // Signaler
            SpiritualActionButton(
                icon = Icons.Outlined.Flag,
                label = "Signaler",
                onClick = { viewModel?.reportVideo(video.id) }
            )
        }

        // Panneau d'informations inférieures (Auteur, Titre, Tradition, Verset)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 80.dp, bottom = 24.dp)
        ) {
            // Badge Tradition / Religion
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✝ ${video.traditionId.uppercase()}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Ligne Auteur + Bouton S'abonner
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = video.author.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "@${video.author}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.width(12.dp))

                Button(
                    onClick = { isSubscribed = !isSubscribed },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSubscribed) Color.White.copy(alpha = 0.3f) else MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (isSubscribed) "Abonné(e)" else "S'abonner",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Titre de la vidéo
            Text(
                text = video.title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clickable { 
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onVideoClick() 
                    }
                    .padding(bottom = 6.dp)
            )

            // Description / Passage biblique ou spirituel
            if (video.description.isNotBlank()) {
                AnimatedVisibility(visible = showVerseBox) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "📖 \"${video.description}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Text(
                    text = if (showVerseBox) "Masquer le passage ▲" else "📖 Voir le passage / verset ▼",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { showVerseBox = !showVerseBox }
                        .padding(vertical = 2.dp)
                )
            }

            // Ligne de progression temporelle interactive au bas
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (durationMs > 0) currentPositionMs.toFloat() / durationMs.toFloat() else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.3f)
            )
        }
    }

    // Modal Bottom Sheet des commentaires spirituels
    if (showCommentsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCommentsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            SpiritualCommentsBottomSheet(
                video = video,
                viewModel = viewModel,
                onClose = { showCommentsSheet = false }
            )
        }
    }

    // Modal Bottom Sheet pour l'éclairage IA de Gemini
    if (showAiInsightSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAiInsightSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            SpiritualAiInsightBottomSheet(
                video = video,
                onClose = { showAiInsightSheet = false }
            )
        }
    }
}

@Composable
fun SpiritualActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    isSpecial: Boolean = false,
    onClick: () -> Unit = {}
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(46.dp)
                .background(
                    if (isSpecial) Color(0xFF2E1C48).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.45f),
                    CircleShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

/**
 * Bottom Sheet des réflexions et commentaires spirituels de la communauté.
 */
@Composable
fun SpiritualCommentsBottomSheet(
    video: Video,
    viewModel: MainViewModel? = null,
    onClose: () -> Unit
) {
    var newCommentText by remember { mutableStateOf("") }
    
    val commentsList by if (viewModel != null) {
        viewModel.getCommentsForVideo(video.id).collectAsState()
    } else {
        remember { mutableStateOf(emptyList<Comment>()) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Réflexions & Échanges (${commentsList.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Fermer")
            }
        }

        Divider(modifier = Modifier.padding(vertical = 8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(commentsList) { comment ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = comment.authorName.take(1),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = comment.authorName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            
                            val timeText = android.text.format.DateUtils.getRelativeTimeSpanString(comment.timestamp).toString()
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { 
                                    if (viewModel != null) {
                                        viewModel.reportComment(comment.id)
                                    }
                                },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Flag,
                                    contentDescription = "Signaler",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = comment.text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Zone d'écriture de commentaire
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newCommentText,
                onValueChange = { newCommentText = it },
                placeholder = { Text("Partagez votre réflexion spirituelle...") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                maxLines = 2
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (newCommentText.isNotBlank()) {
                        viewModel?.addComment(newCommentText.trim(), videoId = video.id)
                        newCommentText = ""
                    }
                },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Publier", tint = Color.White)
            }
        }
    }
}

/**
 * Bottom Sheet d'éclairage spirituel généré par l'IA (Gemini).
 */
@Composable
fun SpiritualAiInsightBottomSheet(
    video: Video,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFFFB703),
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "Éclairage IA Spirituel",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Analyse thématique et réflexions guidées sur « ${video.title} »",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "📌 Thème Central : ${video.category}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ce contenu met en lumière la quête de paix intérieure, la foi vécue au quotidien et le pardon agissant. Il encourage l'âme à lâcher prise sur l'anxiété pour s'ancrer dans la confiance divine.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "🌱 3 Pistes de Méditation :",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))

        val insights = listOf(
            "Comment puis-je appliquer cette parole dans ma journée ?",
            "Quel fardeau puis-je déposer dans la prière dès maintenant ?",
            "Qui autour de moi aurait besoin de recevoir cet encouragement ?"
        )

        insights.forEach { insight ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text("• ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(text = insight, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Compris, poursuivre la méditation")
        }
    }
}

// No more private data class SpiritualComment
