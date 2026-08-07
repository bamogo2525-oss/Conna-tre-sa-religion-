package com.example.ui.screens

import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Video
import com.example.ui.MainViewModel
import com.example.ui.components.VideoCard

@Composable
fun VideoDetailScreen(
    videoId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onVideoClick: (String) -> Unit
) {
    val videos by viewModel.latestVideos.collectAsState()
    val video = videos.find { it.id == videoId }
    val relatedVideos = videos.filter { it.id != videoId }

    val context = LocalContext.current
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var isTtsInitialized by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var spokenDescriptionTitle by remember { mutableStateOf("") }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsEngine?.language = Locale.FRENCH
                isTtsInitialized = true
            }
        }
        ttsEngine = tts
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val speakText: (String, String) -> Unit = { title, text ->
        if (isTtsInitialized && text.isNotBlank()) {
            spokenDescriptionTitle = title
            isSpeaking = true
            ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "TTS_ID")
        }
    }

    val stopTts = {
        ttsEngine?.stop()
        isSpeaking = false
    }

    if (video == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Vidéo introuvable")
        }
    } else {
        var isMeditationMode by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isMeditationMode) Color.Black else MaterialTheme.colorScheme.background)
        ) {
            // Media3 ExoPlayer Video Player
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isMeditationMode) Modifier.fillMaxHeight().weight(1f) else Modifier.aspectRatio(16f / 9f))
                    .background(Color.Black)
                    .then(if (isMeditationMode) Modifier else Modifier.clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))),
                contentAlignment = Alignment.Center
            ) {
                val streamUrl = if (video.videoUrl.isNotBlank() && !video.videoUrl.contains("commondatastorage.googleapis.com")) {
                    video.videoUrl
                } else {
                    "https://www.w3schools.com/html/mov_bbb.mp4"
                }
                val watchHistoryList by viewModel.watchHistory.collectAsState()
                val initialPositionMs = remember(videoId) {
                    watchHistoryList.find { it.videoId == videoId }?.lastPositionMs ?: 0L
                }

                var showResumeIndicator by remember(videoId) { mutableStateOf(initialPositionMs > 0L) }
                LaunchedEffect(videoId) {
                    if (initialPositionMs > 0L) {
                        kotlinx.coroutines.delay(3000)
                        showResumeIndicator = false
                    }
                }

                com.example.ui.components.VideoPlayer(
                    videoUrl = streamUrl,
                    modifier = Modifier.fillMaxSize(),
                    initialPositionMs = initialPositionMs,
                    useController = true,
                    onProgressChanged = { position, duration ->
                        viewModel.saveWatchProgress(video.id, position, duration)
                    }
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = Color.White)
                }

                IconButton(
                    onClick = { isMeditationMode = !isMeditationMode },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isMeditationMode) Icons.Default.FullscreenExit else Icons.Default.SelfImprovement,
                        contentDescription = "Mode Méditation",
                        tint = Color.White
                    )
                }

                if (showResumeIndicator && !isMeditationMode) {
                    val progressMinutes = (initialPositionMs / 1000 / 60)
                    val progressSeconds = (initialPositionMs / 1000 % 60)
                    val progressText = String.format("%02d:%02d", progressMinutes, progressSeconds)
                    Card(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Lecture reprise à $progressText",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!isMeditationMode) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        VideoInfoSection(
                            video = video,
                            onSpeakDescription = {
                                speakText(
                                    "Description de la vidéo",
                                    "Titre : ${video.title}. Auteur : ${video.author}. Vues : ${video.views}. Likes : ${video.likes}. Description : ${video.description.ifBlank { "Aucune description détaillée." }}"
                                )
                            }
                        )
                    }

                    item {
                        VideoActionsRow(
                            video = video,
                            viewModel = viewModel,
                            onMeditationClick = { isMeditationMode = true }
                        )
                    }

                    item {
                        val transcribingIds by viewModel.transcribingVideoIds.collectAsState()
                        val isTranscribing = transcribingIds.contains(videoId)
                        
                        TranscriptionSection(
                            video = video,
                            isTranscribing = isTranscribing,
                            onGenerateClick = {
                                viewModel.generateTranscriptionForVideo(video)
                            },
                            onSpeakTranscription = { text ->
                                speakText("Transcription & Sous-titres", text)
                            }
                        )
                    }

                    item {
                        AuthorCard(video.author)
                    }

                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        Text(
                            text = "Vidéos similaires",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    items(relatedVideos) { related ->
                        VideoCard(video = related, onClick = { onVideoClick(related.id) })
                    }
                }
            } else {
                // Meditation Mode bottom status / exit prompt
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.Black.copy(alpha = 0.8f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Mode Méditation Actif",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = video.title,
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Button(
                            onClick = { isMeditationMode = false },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Text("Quitter", color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            if (isSpeaking) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Synthèse vocale active",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Lecture vocale : $spokenDescriptionTitle",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Synthèse vocale native pour malvoyants",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }
                        }
                        Button(
                            onClick = stopTts,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Arrêter", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Arrêter", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoInfoSection(video: Video, onSpeakDescription: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                text = video.traditionId.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = video.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            lineHeight = 32.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${video.views} vues • ❤️ ${video.likes} likes • il y a 2 jours",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onSpeakDescription,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text("🔊 Écouter les détails (Accessibilité)", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun VideoActionsRow(video: Video, viewModel: MainViewModel, onMeditationClick: () -> Unit) {
    val downloads by viewModel.allOfflineVideos.collectAsState()
    val downloadInfo = downloads.find { it.videoId == video.id }

    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ActionButton(Icons.Default.ThumbUp, "J'aime")
        ActionButton(Icons.Default.ThumbDown, "Dislike")
        ActionButton(Icons.Default.Share, "Partager") {
            val sendIntent = android.content.Intent().apply {
                action = android.content.Intent.ACTION_SEND
                putExtra(android.content.Intent.EXTRA_TEXT, "Regardez cette vidéo spirituelle : ${video.title} par ${video.author}")
                type = "text/plain"
            }
            val shareIntent = android.content.Intent.createChooser(sendIntent, null)
            context.startActivity(shareIntent)
        }
        
        when (downloadInfo?.status) {
            "downloading" -> {
                ActionButton(
                    icon = Icons.Default.Downloading,
                    label = "${downloadInfo.progress}%",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            "downloaded" -> {
                ActionButton(
                    icon = Icons.Default.FileDownloadDone,
                    label = "Prêt",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { viewModel.deleteOfflineVideo(video.id) }
                )
            }
            else -> {
                ActionButton(
                    icon = Icons.Default.Download,
                    label = "Hors-ligne",
                    onClick = { viewModel.downloadVideo(video) }
                )
            }
        }
        
        ActionButton(Icons.Default.SelfImprovement, "Méditation", onClick = onMeditationClick)
        ActionButton(Icons.Default.LibraryAdd, "Enregistrer")
    }
}

@Composable
fun ActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .widthIn(min = 60.dp)
            .testTag("action_button_${label.lowercase().replace(" ", "_")}")
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (tint == MaterialTheme.colorScheme.onBackground) tint.copy(alpha = 0.8f) else tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint.copy(alpha = 0.6f),
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AuthorCard(author: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = author.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = author,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "1.2k abonnés • 45 vidéos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Button(
                onClick = { /* Subscribe */ },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text("S'abonner", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TranscriptionSection(
    video: Video,
    isTranscribing: Boolean,
    onGenerateClick: () -> Unit,
    onSpeakTranscription: (String) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Transcription",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Transcription IA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (video.transcription != null) {
                        IconButton(onClick = { onSpeakTranscription(video.transcription) }) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Écouter les sous-titres",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { isExpanded = !isExpanded }) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "Réduire" else "Développer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (video.transcription == null) {
                Text(
                    text = "Aucune transcription disponible pour cette vidéo. Utilisez notre service IA pour générer automatiquement une transcription textuelle et rendre le contenu recherchable.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onGenerateClick,
                    enabled = !isTranscribing,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTranscribing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Génération en cours...", fontSize = 14.sp)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Générer la transcription", fontSize = 14.sp)
                    }
                }
            } else {
                if (!isExpanded) {
                    Text(
                        text = video.transcription.take(150) + "...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { isExpanded = true },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Lire la suite", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        placeholder = { Text("Rechercher dans la transcription...", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Recherche") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Effacer")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val paragraphs = video.transcription.split("\n\n")
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        paragraphs.forEach { para ->
                            val timestampRegex = """^\[(\d{2}:\d{2})\]\s*(.*)$""".toRegex()
                            val match = timestampRegex.find(para.trim())
                            
                            if (match != null) {
                                val timestamp = match.groupValues[1]
                                val text = match.groupValues[2]
                                
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Text(
                                            text = timestamp,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = highlightText(text, searchQuery, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Text(
                                    text = highlightText(para, searchQuery, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { isExpanded = false },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Réduire la transcription", color = MaterialTheme.colorScheme.primary)
                        }
                        
                        IconButton(
                            onClick = onGenerateClick,
                            enabled = !isTranscribing
                        ) {
                            if (isTranscribing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 1.5.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Régénérer", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun highlightText(
    text: String,
    query: String,
    highlightColor: Color,
    textColorOnHighlight: Color
): androidx.compose.ui.text.AnnotatedString {
    return androidx.compose.ui.text.buildAnnotatedString {
        if (query.isBlank()) {
            append(text)
            return@buildAnnotatedString
        }

        var startIndex = 0
        while (startIndex < text.length) {
            val index = text.indexOf(query, startIndex, ignoreCase = true)
            if (index == -1) {
                append(text.substring(startIndex))
                break
            }

            append(text.substring(startIndex, index))
            pushStyle(androidx.compose.ui.text.SpanStyle(background = highlightColor, color = textColorOnHighlight, fontWeight = FontWeight.Bold))
            append(text.substring(index, index + query.length))
            pop()
            
            startIndex = index + query.length
        }
    }
}
