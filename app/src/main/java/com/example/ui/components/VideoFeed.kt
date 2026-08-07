package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Video

/**
 * Composant VideoFeed pour afficher une liste fluide et stylisée de cartes vidéo.
 * Respecte l'identité visuelle "Sentiers" (Fond sombre #0F111A, accent doré #D4A24C).
 */
@Composable
fun VideoFeed(
    videos: List<Video>,
    onVideoClick: (Video) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    headerContent: (@Composable () -> Unit)? = null
) {
    if (isLoading) {
        ShimmerVideoFeed(
            modifier = modifier,
            cardCount = 3,
            showProgressBar = true
        )
    } else if (videos.isEmpty()) {
        VideoFeedEmptyState(modifier = modifier)
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0F111A))
                .testTag("video_feed"),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            headerContent?.let { header ->
                item {
                    header()
                }
            }

            items(
                items = videos,
                key = { video -> video.id.ifEmpty { video.title } }
            ) { video ->
                VideoFeedCard(
                    video = video,
                    onClick = { onVideoClick(video) },
                    modifier = Modifier.testTag("video_card_${video.id}")
                )
            }
        }
    }
}

/**
 * Carte vidéo individuelle pour le VideoFeed avec vignette, durée, titre, auteur et vues.
 */
@Composable
fun VideoFeedCard(
    video: Video,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    watchProgress: Float = 0.35f
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onClick()
            },
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF161821)
        ),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1C1F2E))
    ) {
        Column {
            // Vignette avec durée
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF141724),
                                Color(0xFF242838),
                                Color(0xFF1C1F2E)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Motif décoratif en arrière-plan de vignette
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFD4A24C).copy(alpha = 0.12f),
                    modifier = Modifier.size(72.dp)
                )

                // Bouton lecture au centre
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0F111A).copy(alpha = 0.65f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Lire la vidéo",
                            tint = Color(0xFFD4A24C),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Badge de durée en bas à droite
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 12.dp, end = 10.dp),
                    color = Color.Black.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = video.duration.ifEmpty { "0:00" },
                        color = Color(0xFFE5E7EB),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                // Badge tradition en haut à gauche
                if (video.traditionId.isNotBlank() && video.traditionId != "general") {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        color = Color(0xFFD4A24C).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = video.traditionId.uppercase(),
                            color = Color(0xFF0F111A),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Indicateur de progression de visionnage stylisé avec le doré de Sentiers (#D4A24C)
                if (watchProgress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(watchProgress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Color(0xFFD4A24C))
                        )
                    }
                }
            }

            // Informations de la vidéo (Titre, Auteur, Vues)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = video.title,
                    color = Color(0xFFF3F4F6),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Auteur
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF242838),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = video.author.take(1).uppercase().ifEmpty { "S" },
                                    color = Color(0xFFD4A24C),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = video.author.ifEmpty { "Sentiers Spirituels" },
                            color = Color(0xFF9CA3AF),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Vues et Bouton Partager
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${formatViews(video.views)} vues",
                            color = Color(0xFF9CA3AF),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        var showShareSheet by remember { mutableStateOf(false) }

                        Surface(
                            onClick = { showShareSheet = true },
                            shape = CircleShape,
                            color = Color(0xFFD4A24C).copy(alpha = 0.15f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Partager",
                                    tint = Color(0xFFD4A24C),
                                    modifier = Modifier.size(14.dp)
                                )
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
        }
    }
}

/**
 * Vue d'état vide si aucune vidéo n'est disponible.
 */
@Composable
fun VideoFeedEmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F111A))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF161821),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.VideocamOff,
                        contentDescription = null,
                        tint = Color(0xFFD4A24C).copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Aucune vidéo trouvée",
                color = Color(0xFFF3F4F6),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Essayez de modifier vos filtres ou explorez d'autres traditions.",
                color = Color(0xFF9CA3AF),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.sp
            )
        }
    }
}

private fun formatViews(views: Int): String {
    return when {
        views >= 1_000_000 -> String.format("%.1fM", views / 1_000_000f)
        views >= 1_000 -> String.format("%.1fk", views / 1_000f)
        else -> views.toString()
    }
}
