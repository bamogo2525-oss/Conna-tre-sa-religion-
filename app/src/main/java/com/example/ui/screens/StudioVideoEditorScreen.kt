package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.firestore.FirestoreService
import com.example.data.model.Video
import com.example.ui.MainViewModel
import kotlinx.coroutines.launch
import java.util.UUID

data class EditorTab(val id: String, val label: String, val icon: ImageVector)

val EDITOR_TABS = listOf(
    EditorTab("trim", "Raccourcir", Icons.Default.ContentCut),
    EditorTab("overlay", "Texte & Verset", Icons.Default.TextFields),
    EditorTab("audio", "Bande son", Icons.Default.LibraryMusic),
    EditorTab("filters", "Ambiance", Icons.Default.Palette),
    EditorTab("publish", "Publier", Icons.Default.Publish)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioVideoEditorScreen(
    viewModel: MainViewModel,
    videoUriString: String,
    initialDurationSec: Int = 15,
    onPublishComplete: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(EDITOR_TABS[0]) }

    // Trim State
    var trimStart by remember { mutableFloatStateOf(0f) }
    var trimEnd by remember { mutableFloatStateOf(initialDurationSec.toFloat()) }

    // Text Overlay State
    var overlayText by remember { mutableStateOf("« La paix est la prière du cœur. »") }
    var textPosition by remember { mutableStateOf("bottom") } // top, center, bottom
    var fontSizeSp by remember { mutableFloatStateOf(18f) }
    var textColor by remember { mutableStateOf(Color.White) }

    // Audio State
    var selectedAudioTrack by remember { mutableStateOf("Méditation Orientale") }
    var musicVolume by remember { mutableFloatStateOf(0.6f) }
    var voiceVolume by remember { mutableFloatStateOf(1.0f) }

    // Filter State
    var activeFilterName by remember { mutableStateOf("Aura Dorée") }

    // Publish Details
    var videoTitle by remember { mutableStateOf("Pensée spirituelle du jour") }
    var videoDescription by remember { mutableStateOf("Partage sur la recherche de la sérénité et la réflexion intérieure.") }
    var selectedCategory by remember { mutableStateOf("Méditation") }
    var isShortFormat by remember { mutableStateOf(true) }
    var isPublishing by remember { mutableStateOf(false) }

    // ExoPlayer setup
    val exoPlayer = remember(videoUriString) {
        val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115.0.0.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context)
            .setDataSourceFactory(httpDataSourceFactory)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
                try {
                    if ((videoUriString.startsWith("content://") || videoUriString.startsWith("http")) && !videoUriString.contains("commondatastorage.googleapis.com")) {
                        setMediaItem(MediaItem.fromUri(Uri.parse(videoUriString)))
                    } else {
                        // Fallback sample stream
                        setMediaItem(MediaItem.fromUri("https://www.w3schools.com/html/mov_bbb.mp4"))
                    }
                    addListener(object : androidx.media3.common.Player.Listener {
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            setMediaItem(MediaItem.fromUri(Uri.parse("https://www.w3schools.com/html/mov_bbb.mp4")))
                            prepare()
                            playWhenReady = true
                        }
                    })
                    prepare()
                    playWhenReady = true
                    repeatMode = ExoPlayer.REPEAT_MODE_ALL
                } catch (e: Exception) {
                    // Ignore player errors in preview
                }
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Éditeur de vidéo spirituelle", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            currentTab = EDITOR_TABS.last()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Suivant")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Video Preview Box with Overlay Render
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Atmospheric Color Filter Overlay
                val overlayColor = when (activeFilterName) {
                    "Aura Dorée" -> Color(0x33FFD700)
                    "Sérénité Bleu" -> Color(0x3300BFFF)
                    "Crépuscule" -> Color(0x338A2BE2)
                    "Noir & Blanc Sacré" -> Color(0x66000000)
                    else -> Color.Transparent
                }
                Box(modifier = Modifier.fillMaxSize().background(overlayColor))

                // Render Subtitle / Text Overlay
                if (overlayText.isNotBlank()) {
                    val alignment = when (textPosition) {
                        "top" -> Alignment.TopCenter
                        "center" -> Alignment.Center
                        else -> Alignment.BottomCenter
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = alignment
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = overlayText,
                                color = textColor,
                                fontSize = fontSizeSp.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Timeline / Playback bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }) {
                    Icon(
                        if (exoPlayer.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause"
                    )
                }

                Text(
                    text = "${formatSec(trimStart.toInt())} / ${formatSec(trimEnd.toInt())}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row {
                    AssistChip(
                        onClick = { activeFilterName = "Naturel" },
                        label = { Text("Réinitialiser") },
                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                }
            }

            // Bottom Tools Tab Bar
            ScrollableTabRow(
                selectedTabIndex = EDITOR_TABS.indexOf(currentTab),
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 8.dp
            ) {
                EDITOR_TABS.forEach { tab ->
                    Tab(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        text = { Text(tab.label, fontSize = 12.sp) },
                        icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            // Tool Option View Panel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                when (currentTab.id) {
                    "trim" -> TrimControlPanel(
                        trimStart = trimStart,
                        trimEnd = trimEnd,
                        maxDuration = initialDurationSec.toFloat(),
                        onStartChange = { trimStart = it },
                        onEndChange = { trimEnd = it }
                    )

                    "overlay" -> TextOverlayControlPanel(
                        overlayText = overlayText,
                        onTextChange = { overlayText = it },
                        textPosition = textPosition,
                        onPositionChange = { textPosition = it },
                        fontSizeSp = fontSizeSp,
                        onFontSizeChange = { fontSizeSp = it }
                    )

                    "audio" -> AudioControlPanel(
                        selectedAudio = selectedAudioTrack,
                        onAudioSelect = { selectedAudioTrack = it },
                        musicVolume = musicVolume,
                        onMusicVolumeChange = { musicVolume = it },
                        voiceVolume = voiceVolume,
                        onVoiceVolumeChange = { voiceVolume = it }
                    )

                    "filters" -> FilterControlPanel(
                        activeFilter = activeFilterName,
                        onFilterSelect = { activeFilterName = it }
                    )

                    "publish" -> PublishControlPanel(
                        title = videoTitle,
                        onTitleChange = { videoTitle = it },
                        description = videoDescription,
                        onDescriptionChange = { videoDescription = it },
                        category = selectedCategory,
                        onCategoryChange = { selectedCategory = it },
                        isShort = isShortFormat,
                        onIsShortChange = { isShortFormat = it },
                        isPublishing = isPublishing,
                        onPublishClick = {
                            isPublishing = true
                            scope.launch {
                                val newVid = Video(
                                    id = UUID.randomUUID().toString(),
                                    title = videoTitle,
                                    description = videoDescription,
                                    author = "Créateur Sentiers",
                                    duration = formatSec((trimEnd - trimStart).toInt()),
                                    traditionId = selectedCategory.lowercase(),
                                    views = 1,
                                    thumbnail = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=500",
                                    type = if (isShortFormat) "short" else "teaching",
                                    category = selectedCategory,
                                    timestamp = System.currentTimeMillis(),
                                    isShort = isShortFormat,
                                    videoUrl = videoUriString,
                                    tags = listOf("Spirituel", selectedCategory, activeFilterName)
                                )

                                viewModel.publishVideo(newVid) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Vidéo spirituelle et transcription IA publiées !")
                                    }
                                    isPublishing = false
                                    onPublishComplete()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TrimControlPanel(
    trimStart: Float,
    trimEnd: Float,
    maxDuration: Float,
    onStartChange: (Float) -> Unit,
    onEndChange: (Float) -> Unit
) {
    Column {
        Text("Découpe du début & fin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        Text("Début: ${formatSec(trimStart.toInt())}", style = MaterialTheme.typography.labelSmall)
        Slider(
            value = trimStart,
            onValueChange = { if (it < trimEnd - 1f) onStartChange(it) },
            valueRange = 0f..maxDuration
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text("Fin: ${formatSec(trimEnd.toInt())}", style = MaterialTheme.typography.labelSmall)
        Slider(
            value = trimEnd,
            onValueChange = { if (it > trimStart + 1f) onEndChange(it) },
            valueRange = 0f..maxDuration
        )
    }
}

@Composable
fun TextOverlayControlPanel(
    overlayText: String,
    onTextChange: (String) -> Unit,
    textPosition: String,
    onPositionChange: (String) -> Unit,
    fontSizeSp: Float,
    onFontSizeChange: (Float) -> Unit
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Incruster une citation ou prière", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = overlayText,
            onValueChange = onTextChange,
            label = { Text("Texte incrusté") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Position du texte", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            FilterChip(
                selected = textPosition == "top",
                onClick = { onPositionChange("top") },
                label = { Text("Haut") }
            )
            FilterChip(
                selected = textPosition == "center",
                onClick = { onPositionChange("center") },
                label = { Text("Centre") }
            )
            FilterChip(
                selected = textPosition == "bottom",
                onClick = { onPositionChange("bottom") },
                label = { Text("Bas") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Taille de police: ${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = fontSizeSp,
            onValueChange = onFontSizeChange,
            valueRange = 12f..32f
        )
    }
}

@Composable
fun AudioControlPanel(
    selectedAudio: String,
    onAudioSelect: (String) -> Unit,
    musicVolume: Float,
    onMusicVolumeChange: (Float) -> Unit,
    voiceVolume: Float,
    onVoiceVolumeChange: (Float) -> Unit
) {
    val tracks = listOf("Méditation Orientale", "Chant Soufi", "Cloches Zen", "Sitar Mystique", "Aucun")

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Bande son & Musique de fond", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tracks) { track ->
                FilterChip(
                    selected = selectedAudio == track,
                    onClick = { onAudioSelect(track) },
                    label = { Text(track) },
                    leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Volume de la musique (${(musicVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
        Slider(value = musicVolume, onValueChange = onMusicVolumeChange)

        Spacer(modifier = Modifier.height(12.dp))
        Text("Volume de la voix d'origine (${(voiceVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
        Slider(value = voiceVolume, onValueChange = onVoiceVolumeChange)
    }
}

@Composable
fun FilterControlPanel(
    activeFilter: String,
    onFilterSelect: (String) -> Unit
) {
    val filters = listOf("Naturel", "Aura Dorée", "Sérénité Bleu", "Crépuscule", "Noir & Blanc Sacré")

    Column {
        Text("Ambiance visuelle & Filtres", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filters) { fName ->
                Card(
                    modifier = Modifier
                        .width(110.dp)
                        .clickable { onFilterSelect(fName) }
                        .border(
                            width = if (activeFilter == fName) 2.dp else 0.dp,
                            color = if (activeFilter == fName) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(fName, fontSize = 11.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun PublishControlPanel(
    title: String,
    onTitleChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    isShort: Boolean,
    onIsShortChange: (Boolean) -> Unit,
    isPublishing: Boolean,
    onPublishClick: () -> Unit
) {
    val categories = listOf("Méditation", "Sagesse", "Prière", "Témoignage", "Enseignement")

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Informations de publication", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text("Titre de la vidéo") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Catégorie spirituelle", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { onCategoryChange(cat) },
                    label = { Text(cat) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Format Court (Short Sentiers)")
            Switch(checked = isShort, onCheckedChange = onIsShortChange)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onPublishClick,
            enabled = !isPublishing && title.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (isPublishing) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
            } else {
                Icon(Icons.Default.Publish, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Publier la vidéo spirituelle", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatSec(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}
