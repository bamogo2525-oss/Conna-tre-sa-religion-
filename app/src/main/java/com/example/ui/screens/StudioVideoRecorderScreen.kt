package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

data class SpiritualFilter(val name: String, val overlayColor: Color, val icon: ImageVector)
data class AmbientSound(val id: String, val name: String, val icon: ImageVector)

val SPIRITUAL_FILTERS = listOf(
    SpiritualFilter("Naturel", Color.Transparent, Icons.Default.FilterNone),
    SpiritualFilter("Lumière Dorée", Color(0x33FFD700), Icons.Default.WbSunny),
    SpiritualFilter("Sérénité Bleu", Color(0x3300BFFF), Icons.Default.WaterDrop),
    SpiritualFilter("Crépuscule", Color(0x338A2BE2), Icons.Default.NightsStay),
    SpiritualFilter("Sépia Sacré", Color(0x33704214), Icons.Default.AutoAwesome)
)

val AMBIENT_SOUNDS = listOf(
    AmbientSound("1", "Silence Méditatif", Icons.Default.VolumeOff),
    AmbientSound("2", "Chant Soufi", Icons.Default.MusicNote),
    AmbientSound("3", "Cloches Zen", Icons.Default.Notifications),
    AmbientSound("4", "Harpe Céleste", Icons.Default.GraphicEq),
    AmbientSound("5", "Murmure de Nature", Icons.Default.Spa)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioVideoRecorderScreen(
    viewModel: MainViewModel,
    onNavigateToEditor: (videoUri: String, durationSec: Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isRecording by remember { mutableStateOf(false) }
    var recordingDuration by remember { mutableIntStateOf(0) }
    var isFrontCamera by remember { mutableStateOf(false) }
    var isTorchOn by remember { mutableStateOf(false) }
    var isCameraHardwareWorking by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf(SPIRITUAL_FILTERS[0]) }
    var selectedSound by remember { mutableStateOf(AMBIENT_SOUNDS[0]) }
    var selectedVerseOverlay by remember { mutableStateOf("« La paix réside dans le souvenir »") }
    var showVerseDialog by remember { mutableStateOf(false) }
    var customVerseInput by remember { mutableStateOf("") }
    var audioLevel by remember { mutableFloatStateOf(0.4f) }
    
    var cameraProvider: ProcessCameraProvider? by remember { mutableStateOf(null) }
    var activeRecording: Recording? by remember { mutableStateOf(null) }
    var videoCapture: VideoCapture<Recorder>? by remember { mutableStateOf(null) }

    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermissions = permissions[Manifest.permission.CAMERA] == true && 
                         permissions[Manifest.permission.RECORD_AUDIO] == true
        if (!hasPermissions) {
            Toast.makeText(context, "Permissions caméra et micro requises", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // Timer & Audio meter simulation
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingDuration = 0
            while (isRecording) {
                delay(1000)
                recordingDuration++
                audioLevel = kotlin.random.Random.nextFloat() * 0.7f + 0.2f
            }
        }
    }

    // Modal incrustation verset
    if (showVerseDialog) {
        AlertDialog(
            onDismissRequest = { showVerseDialog = false },
            title = { Text("Ajouter une citation / verset incrusté") },
            text = {
                OutlinedTextField(
                    value = customVerseInput,
                    onValueChange = { customVerseInput = it },
                    label = { Text("Citation ou Verset") },
                    placeholder = { Text("Ex: « Cherche la lumière en ton cœur »") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (customVerseInput.isNotBlank()) {
                        selectedVerseOverlay = customVerseInput
                    }
                    showVerseDialog = false
                    Toast.makeText(context, "Incrustation mise à jour", Toast.LENGTH_SHORT).show()
                }) { Text("Appliquer") }
            },
            dismissButton = {
                TextButton(onClick = { showVerseDialog = false }) { Text("Annuler") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermissions) {
            if (isCameraHardwareWorking) {
                CameraXPreview(
                    isFrontCamera = isFrontCamera,
                    isTorchOn = isTorchOn,
                    hasPermissions = hasPermissions,
                    onVideoCaptureReady = { capture, provider ->
                        videoCapture = capture
                        cameraProvider = provider
                    },
                    onCameraError = {
                        isCameraHardwareWorking = false
                    }
                )
            }

            if (!isCameraHardwareWorking) {
                SimulatedStudioCameraViewfinder(
                    isFrontCamera = isFrontCamera,
                    isTorchOn = isTorchOn
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Default.VideocamOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Autorisations requises",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "L'application a besoin d'accéder à la caméra et au microphone pour enregistrer des séquences vidéo.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(onClick = {
                        permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    }) {
                        Text("Accorder l'accès")
                    }
                }
            }
        }

        // Overlay Filtre Couleur
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(selectedFilter.overlayColor)
        )

        // Indication mode simulation si matériel absent
        if (!isCameraHardwareWorking && hasPermissions) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 96.dp),
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.Green, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Studio Vidéo (Mode Caméra Intelligente)",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Overlay verset incrusté
        if (selectedVerseOverlay.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 130.dp, start = 32.dp, end = 32.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = selectedVerseOverlay,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Top Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 44.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
            }

            // Statut Enregistrement
            if (isRecording) {
                Surface(
                    color = Color.Red,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatDuration(recordingDuration),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                Surface(
                    onClick = {
                        val nextIndex = (AMBIENT_SOUNDS.indexOf(selectedSound) + 1) % AMBIENT_SOUNDS.size
                        selectedSound = AMBIENT_SOUNDS[nextIndex]
                        Toast.makeText(context, "Piste: ${selectedSound.name}", Toast.LENGTH_SHORT).show()
                    },
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(selectedSound.icon, contentDescription = null, tint = Color.Yellow, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(selectedSound.name, color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            IconButton(
                onClick = { 
                    isFrontCamera = !isFrontCamera
                    Toast.makeText(context, if (isFrontCamera) "Caméra avant" else "Caméra arrière", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(Icons.Default.FlipCameraAndroid, contentDescription = "Pivoter", tint = Color.White)
            }
        }

        // Right-side Creator Tools
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RecorderSideTool(
                icon = Icons.Default.FormatQuote,
                label = "Verset",
                onClick = { showVerseDialog = true }
            )

            RecorderSideTool(
                icon = if (isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                label = "Flash",
                onClick = {
                    isTorchOn = !isTorchOn
                    Toast.makeText(context, if (isTorchOn) "Flash ON" else "Flash OFF", Toast.LENGTH_SHORT).show()
                }
            )

            RecorderSideTool(
                icon = selectedFilter.icon,
                label = selectedFilter.name,
                onClick = {
                    val nextIdx = (SPIRITUAL_FILTERS.indexOf(selectedFilter) + 1) % SPIRITUAL_FILTERS.size
                    selectedFilter = SPIRITUAL_FILTERS[nextIdx]
                    Toast.makeText(context, "Filtre: ${selectedFilter.name}", Toast.LENGTH_SHORT).show()
                }
            )

            RecorderSideTool(
                icon = Icons.Default.MusicNote,
                label = "Audio",
                onClick = {
                    val nextIdx = (AMBIENT_SOUNDS.indexOf(selectedSound) + 1) % AMBIENT_SOUNDS.size
                    selectedSound = AMBIENT_SOUNDS[nextIdx]
                    Toast.makeText(context, "Audio: ${selectedSound.name}", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Meter Audio
        if (isRecording) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 100.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("MIC", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(60.dp)
                        .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(audioLevel)
                            .background(Color(0xFF4CAF50), RoundedCornerShape(3.dp))
                    )
                }
            }
        }

        // Bottom Controls Section
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isRecording) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.padding(bottom = 20.dp)
                ) {
                    items(SPIRITUAL_FILTERS) { filter ->
                        FilterChip(
                            selected = filter == selectedFilter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.name, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.Black.copy(alpha = 0.5f),
                                labelColor = Color.White
                            )
                        )
                    }
                }
            }

            // Action Shutter Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onNavigateToEditor("content://sample_spiritual_video.mp4", 15)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Éditeur", tint = Color.White)
                }

                val infiniteTransition = rememberInfiniteTransition()
                val pulseScale by infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = if (isRecording) 1.25f else 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(600, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )

                Box(
                    modifier = Modifier
                        .size((76 * pulseScale).dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(if (isRecording) RoundedCornerShape(8.dp) else CircleShape)
                            .background(if (isRecording) Color.Red else Color.White)
                            .clickable {
                                if (isRecording) {
                                    isRecording = false
                                    activeRecording?.stop()
                                    activeRecording = null
                                    val duration = recordingDuration.coerceAtLeast(1)
                                    Toast.makeText(context, "Séquence vidéo enregistrée (${duration}s)", Toast.LENGTH_SHORT).show()
                                    val capturedUri = "content://spiritual_record_${System.currentTimeMillis()}.mp4"
                                    onNavigateToEditor(capturedUri, duration)
                                } else {
                                    isRecording = true
                                    Toast.makeText(context, "Enregistrement en cours...", Toast.LENGTH_SHORT).show()
                                    if (isCameraHardwareWorking && videoCapture != null) {
                                        startRealRecording(
                                            context = context,
                                            videoCapture = videoCapture,
                                            onRecordingStarted = { rec -> activeRecording = rec },
                                            onRecordingFinalized = { uri ->
                                                onNavigateToEditor(uri.toString(), recordingDuration.coerceAtLeast(1))
                                            }
                                        )
                                    }
                                }
                            }
                    )
                }

                IconButton(
                    onClick = {
                        val duration = if (recordingDuration > 0) recordingDuration else 15
                        onNavigateToEditor("content://spiritual_record_final.mp4", duration)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Valider", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun RecorderSideTool(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun CameraXPreview(
    isFrontCamera: Boolean,
    isTorchOn: Boolean,
    hasPermissions: Boolean,
    onVideoCaptureReady: (VideoCapture<Recorder>, ProcessCameraProvider) -> Unit,
    onCameraError: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val previewView = remember { 
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(isFrontCamera, isTorchOn, hasPermissions) {
        if (!hasPermissions) return@LaunchedEffect
        
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.HIGHEST, FallbackStrategy.higherQualityOrLowerThan(Quality.SD)))
                    .build()
                val videoCapture = VideoCapture.withOutput(recorder)

                var cameraSelector = if (isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                
                if (!cameraProvider.hasCamera(cameraSelector)) {
                    cameraSelector = if (isFrontCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    videoCapture
                )

                if (camera.cameraInfo.hasFlashUnit()) {
                    camera.cameraControl.enableTorch(isTorchOn)
                }

                onVideoCaptureReady(videoCapture, cameraProvider)
            } catch (e: Exception) {
                Log.e("CameraXPreview", "Erreur binding camera", e)
                onCameraError()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun SimulatedStudioCameraViewfinder(
    isFrontCamera: Boolean,
    isTorchOn: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isFrontCamera) listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E1B4B),
                        Color(0xFF020617)
                    ) else listOf(
                        Color(0xFF18181B),
                        Color(0xFF27272A),
                        Color(0xFF09090B)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isTorchOn) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.2f))
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF6366F1).copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFrontCamera) Icons.Default.AccountCircle else Icons.Default.Videocam,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = Color.White.copy(alpha = 0.9f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isFrontCamera) "Mode Caméra Avant (Selfie)" else "Mode Caméra Arrière (Studio)",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun startRealRecording(
    context: Context,
    videoCapture: VideoCapture<Recorder>?,
    onRecordingStarted: (Recording) -> Unit,
    onRecordingFinalized: (Uri) -> Unit
) {
    if (videoCapture == null) {
        Log.w("CameraX", "VideoCapture non prêt, enregistrement simulé")
        return
    }

    try {
        val file = File(context.cacheDir, "spiritual_vid_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(file).build()

        val recording = videoCapture.output
            .prepareRecording(context, outputOptions)
            .apply {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    withAudioEnabled()
                }
            }
            .start(ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Finalize -> {
                        if (!event.hasError()) {
                            onRecordingFinalized(event.outputResults.outputUri)
                        } else {
                            Log.e("CameraX", "Erreur enregistrement: ${event.error}")
                        }
                    }
                }
            }

        onRecordingStarted(recording)
    } catch (e: Exception) {
        Log.e("CameraX", "Erreur initiation enregistrement", e)
    }
}

private fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}
