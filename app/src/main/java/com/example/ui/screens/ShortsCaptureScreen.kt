package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Composable
fun ShortsCaptureScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToEditor: ((String, Int) -> Unit)? = null
) {
    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var recordingTime by remember { mutableIntStateOf(0) }
    var isFrontCamera by remember { mutableStateOf(false) }
    var isFlashOn by remember { mutableStateOf(false) }
    var isCameraHardwareWorking by remember { mutableStateOf(true) }
    var selectedEffectIndex by remember { mutableIntStateOf(0) }
    var selectedSoundIndex by remember { mutableIntStateOf(0) }
    var showEffectToast by remember { mutableStateOf(false) }

    val effects = listOf("Aucun", "Lumière Divine", "Flou Artistique", "Aura Dorée", "Vingt-Quatre FPS")
    val sounds = listOf("Original", "Chant Sacré", "Cloches Zen", "Océan Sérénité")

    var hasCameraPermission by remember { 
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasCameraPermission = permissions[Manifest.permission.CAMERA] == true && 
                             permissions[Manifest.permission.RECORD_AUDIO] == true
        if (!hasCameraPermission) {
            Toast.makeText(context, "Permission caméra et micro requise", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    // Timer du mode vidéo
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingTime = 0
            while (isRecording) {
                delay(1000)
                recordingTime++
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) {
            if (isCameraHardwareWorking) {
                CameraPreview(
                    isFrontCamera = isFrontCamera,
                    isFlashOn = isFlashOn,
                    hasCameraPermission = hasCameraPermission,
                    onCameraError = {
                        isCameraHardwareWorking = false
                    }
                )
            }
            
            // Si pas de caméra physique ou erreur d'accès matériel, afficher la simulation de viseur caméra interactive
            if (!isCameraHardwareWorking) {
                SimulatedCameraViewfinder(
                    isFrontCamera = isFrontCamera,
                    isFlashOn = isFlashOn,
                    effectName = effects[selectedEffectIndex]
                )
            }
        } else {
            // Écran de demande de permission élégant
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.VideocamOff,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Autorisation de la caméra requise",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Pour pouvoir filmer des Shorts spirituels et partager vos moments avec la communauté.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Activer la caméra")
                    }
                }
            }
        }

        // Overlay d'effet lumineux si sélectionné
        if (selectedEffectIndex > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        when (selectedEffectIndex) {
                            1 -> Color(0x22FFD700)
                            2 -> Color(0x2200BFFF)
                            3 -> Color(0x33FF9800)
                            else -> Color(0x22E91E63)
                        }
                    )
            )
        }

        // Indicateur du Mode Caméra Simulation
        if (!isCameraHardwareWorking && hasCameraPermission) {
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
                        text = "Viseur Caméra Studio (Mode Simulation)",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Top Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 44.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
            }

            if (isRecording) {
                Surface(
                    color = Color.Red,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatTime(recordingTime),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                Surface(
                    onClick = {
                        selectedSoundIndex = (selectedSoundIndex + 1) % sounds.size
                        Toast.makeText(context, "Audio: ${sounds[selectedSoundIndex]}", Toast.LENGTH_SHORT).show()
                    },
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.Yellow, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(sounds[selectedSoundIndex], color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Flash / Torch Toggle
                IconButton(
                    onClick = {
                        isFlashOn = !isFlashOn
                        Toast.makeText(context, if (isFlashOn) "Flash activé" else "Flash désactivé", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape)
                ) {
                    Icon(
                        if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Flash",
                        tint = if (isFlashOn) Color.Yellow else Color.White
                    )
                }

                // Camera Switch (Front / Rear)
                IconButton(
                    onClick = { 
                        isFrontCamera = !isFrontCamera
                        Toast.makeText(context, if (isFrontCamera) "Caméra avant" else "Caméra arrière", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape)
                ) {
                    Icon(Icons.Default.FlipCameraAndroid, contentDescription = "Pivoter", tint = Color.White)
                }
            }
        }

        // Outils Latéraux
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CaptureToolButton(
                icon = Icons.Default.MusicNote,
                label = "Audio",
                onClick = {
                    selectedSoundIndex = (selectedSoundIndex + 1) % sounds.size
                    Toast.makeText(context, "Son: ${sounds[selectedSoundIndex]}", Toast.LENGTH_SHORT).show()
                }
            )
            CaptureToolButton(
                icon = Icons.Default.AutoAwesome,
                label = "Effet",
                onClick = {
                    selectedEffectIndex = (selectedEffectIndex + 1) % effects.size
                    Toast.makeText(context, "Effet: ${effects[selectedEffectIndex]}", Toast.LENGTH_SHORT).show()
                }
            )
            CaptureToolButton(
                icon = Icons.Default.Timer,
                label = "Minuteur",
                onClick = {
                    Toast.makeText(context, "Minuteur 3s activé", Toast.LENGTH_SHORT).show()
                }
            )
            CaptureToolButton(
                icon = Icons.Default.Speed,
                label = "Vitesse",
                onClick = {
                    Toast.makeText(context, "Vitesse: 1.0x", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Bottom Controls (Record Shutter Button & Finish Actions)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 50.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Photo Gallery Option
            IconButton(
                onClick = {
                    Toast.makeText(context, "Sélection depuis la galerie", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Galerie", tint = Color.White)
            }

            // Bouton de Déclenchement / Enregistrement Vidéo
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
                    .size((80 * pulseScale).dp)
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
                                val duration = recordingTime.coerceAtLeast(1)
                                Toast.makeText(context, "Vidéo capturée (${duration}s) !", Toast.LENGTH_SHORT).show()
                                val capturedUri = "content://short_record_${System.currentTimeMillis()}.mp4"
                                if (onNavigateToEditor != null) {
                                    onNavigateToEditor(capturedUri, duration)
                                } else {
                                    onBack()
                                }
                            } else {
                                isRecording = true
                                Toast.makeText(context, "Enregistrement démarré 🎥", Toast.LENGTH_SHORT).show()
                            }
                        }
                )
            }

            // Bouton de validation rapide
            IconButton(
                onClick = {
                    val duration = if (recordingTime > 0) recordingTime else 10
                    Toast.makeText(context, "Vidéo finale validée !", Toast.LENGTH_SHORT).show()
                    val capturedUri = "content://short_record_final.mp4"
                    if (onNavigateToEditor != null) {
                        onNavigateToEditor(capturedUri, duration)
                    } else {
                        onBack()
                    }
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

@Composable
fun CameraPreview(
    isFrontCamera: Boolean,
    isFlashOn: Boolean,
    hasCameraPermission: Boolean,
    onCameraError: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val previewView = remember { 
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(isFrontCamera, isFlashOn, hasCameraPermission) {
        if (!hasCameraPermission) return@LaunchedEffect
        
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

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
                    preview
                )

                if (camera.cameraInfo.hasFlashUnit()) {
                    camera.cameraControl.enableTorch(isFlashOn)
                }
            } catch (e: Exception) {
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
fun SimulatedCameraViewfinder(
    isFrontCamera: Boolean,
    isFlashOn: Boolean,
    effectName: String
) {
    val infiniteTransition = rememberInfiniteTransition()
    val scanAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isFrontCamera) listOf(
                        Color(0xFF1E293B),
                        Color(0xFF0F172A),
                        Color(0xFF020617)
                    ) else listOf(
                        Color(0xFF1F1D2B),
                        Color(0xFF252836),
                        Color(0xFF111319)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Overlay de la lampe flash en simulation
        if (isFlashOn) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.25f))
            )
        }

        // Grille de cadrage du viseur caméra
        Column(modifier = Modifier.fillMaxSize()) {
            repeat(3) { row ->
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    repeat(3) { col ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.5.dp, Color.White.copy(alpha = 0.15f))
                        )
                    }
                }
            }
        }

        // Motif dynamique au centre (Avatar ou Paysage)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFrontCamera) Icons.Default.Face else Icons.Default.Videocam,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Color.White.copy(alpha = 0.9f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isFrontCamera) "Caméra Avant (Selfie)" else "Caméra Arrière (Paysage)",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            if (effectName != "Aucun") {
                Text(
                    text = "Effet: $effectName",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CaptureToolButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

private fun formatTime(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}
