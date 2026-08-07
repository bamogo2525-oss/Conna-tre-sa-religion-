package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SpiritualPracticeLog
import com.example.ui.viewmodel.SpiritualPracticeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpiritualPracticeTrackerScreen(
    viewModel: SpiritualPracticeViewModel,
    onBack: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current

    val allLogs by viewModel.allLogs.collectAsState()
    val todayLogs by viewModel.todayLogs.collectAsState()
    val todayTotalMinutes by viewModel.todayTotalMinutes.collectAsState()
    val todayMeditationMinutes by viewModel.todayMeditationMinutes.collectAsState()
    val todayReadingMinutes by viewModel.todayReadingMinutes.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState()
    val dailyGoalMinutes by viewModel.dailyGoalMinutes.collectAsState()

    val isTimerRunning by viewModel.isTimerRunning.collectAsState()
    val timerSeconds by viewModel.timerElapsedSeconds.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()

    var showManualAddDialog by remember { mutableStateOf(false) }
    var showSaveTimerDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Suivi Spirituel Quotidien", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Méditation & Lecture spirituelle", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Card résumé : Objectif quotidien & Série (Streak)
            item {
                GoalAndStreakCard(
                    todayTotalMinutes = todayTotalMinutes,
                    dailyGoalMinutes = dailyGoalMinutes,
                    streakDays = streakDays,
                    meditationMinutes = todayMeditationMinutes,
                    readingMinutes = todayReadingMinutes
                )
            }

            // Section Minuteur interactif en direct
            item {
                InteractiveTimerCard(
                    selectedType = selectedType,
                    isTimerRunning = isTimerRunning,
                    timerSeconds = timerSeconds,
                    onSelectType = { viewModel.setSelectedType(it) },
                    onStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.startTimer()
                    },
                    onPause = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.pauseTimer()
                    },
                    onReset = {
                        viewModel.resetTimer()
                    },
                    onSave = {
                        showSaveTimerDialog = true
                    }
                )
            }

            // Enregistrement manuel rapide
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Journal des sessions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = { showManualAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_manual_practice_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ajouter manuellement", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Liste des sessions enregistrées
            if (allLogs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Aucune session enregistrée", fontWeight = FontWeight.Bold)
                            Text("Lancez le minuteur ci-dessus ou ajoutez une session de méditation/lecture.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                items(allLogs, key = { it.id }) { log ->
                    PracticeLogItemCard(
                        log = log,
                        onDelete = { viewModel.deleteSession(log.id) }
                    )
                }
            }
        }
    }

    // Dialogue d'enregistrement de la session du minuteur
    if (showSaveTimerDialog) {
        SaveTimerSessionDialog(
            defaultType = selectedType,
            elapsedMinutes = Math.max(1, (timerSeconds / 60).toInt()),
            onDismiss = { showSaveTimerDialog = false },
            onConfirm = { title, notes ->
                viewModel.finishAndSaveTimerSession(title, notes)
                showSaveTimerDialog = false
            }
        )
    }

    // Dialogue de saisie manuelle de session
    if (showManualAddDialog) {
        AddManualPracticeDialog(
            onDismiss = { showManualAddDialog = false },
            onConfirm = { type, duration, title, notes ->
                viewModel.logPracticeSession(type, duration, title, notes)
                showManualAddDialog = false
            }
        )
    }
}

@Composable
private fun GoalAndStreakCard(
    todayTotalMinutes: Int,
    dailyGoalMinutes: Int,
    streakDays: Int,
    meditationMinutes: Int,
    readingMinutes: Int
) {
    val progress = (todayTotalMinutes.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "progressAnimation")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Objectif Quotidien",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$todayTotalMinutes / $dailyGoalMinutes minutes accumulées",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Badge de série consécutive (Streak)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFF9800).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Whatshot,
                            contentDescription = "Série",
                            tint = Color(0xFFFF9800),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$streakDays ${if (streakDays > 1) "Jours" else "Jour"}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Barre de progression
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Répartition Méditation vs Lecture Spirituelle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("Méditation", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${meditationMinutes} min", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFF009688),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("Lecture spirituelle", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${readingMinutes} min", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveTimerCard(
    selectedType: String,
    isTimerRunning: Boolean,
    timerSeconds: Long,
    onSelectType: (String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit
) {
    val types = listOf(
        SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION to Icons.Default.SelfImprovement,
        SpiritualPracticeLog.PRACTICE_TYPE_READING to Icons.Default.MenuBook,
        SpiritualPracticeLog.PRACTICE_TYPE_PRAYER to Icons.Default.AutoAwesome,
        SpiritualPracticeLog.PRACTICE_TYPE_STUDY to Icons.Default.Book
    )

    val minutes = timerSeconds / 60
    val seconds = timerSeconds % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Minuteur de Pratique",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Sélection du type
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(types) { (typeName, icon) ->
                    val isSelected = typeName == selectedType
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectType(typeName) },
                        label = { Text(typeName, fontSize = 12.sp) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Affichage grand chrono
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(CircleShape)
                    .background(
                        if (isTimerRunning) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timeFormatted,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isTimerRunning) "En cours..." else "Prêt",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Boutons d'action du chronomètre
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isTimerRunning) {
                    Button(
                        onClick = onStart,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("start_timer_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Démarrer")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Démarrer", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onPause,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.testTag("pause_timer_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pause", fontWeight = FontWeight.Bold)
                    }
                }

                if (timerSeconds > 0) {
                    OutlinedButton(
                        onClick = onSave,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("save_timer_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
                    }

                    IconButton(onClick = onReset) {
                        Icon(Icons.Default.Refresh, contentDescription = "Réinitialiser")
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeLogItemCard(
    log: SpiritualPracticeLog,
    onDelete: () -> Unit
) {
    val (icon, badgeColor) = when (log.practiceType) {
        SpiritualPracticeLog.PRACTICE_TYPE_READING -> Icons.Default.MenuBook to Color(0xFF009688)
        SpiritualPracticeLog.PRACTICE_TYPE_PRAYER -> Icons.Default.AutoAwesome to Color(0xFF9C27B0)
        SpiritualPracticeLog.PRACTICE_TYPE_STUDY -> Icons.Default.Book to Color(0xFF3F51B5)
        else -> Icons.Default.SelfImprovement to MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.titleOrTopic.ifBlank { log.practiceType },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${log.practiceType} • ${log.durationMinutes} min • ${log.dateString}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (log.notes.isNotBlank()) {
                    Text(
                        text = log.notes,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SaveTimerSessionDialog(
    defaultType: String,
    elapsedMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (title: String, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enregistrer la session ($elapsedMinutes min)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ajoutez des détails sur votre session de $defaultType.", fontSize = 12.sp)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Sujet ou Titre (Optionnel)") },
                    placeholder = { Text("Ex: Silence du matin, Psaume 23...") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes & Réflexions (Optionnel)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(title, notes) }) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
private fun AddManualPracticeDialog(
    onDismiss: () -> Unit,
    onConfirm: (type: String, duration: Int, title: String, notes: String) -> Unit
) {
    var selectedType by remember { mutableStateOf(SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION) }
    var durationText by remember { mutableStateOf("15") }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val types = listOf(
        SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION,
        SpiritualPracticeLog.PRACTICE_TYPE_READING,
        SpiritualPracticeLog.PRACTICE_TYPE_PRAYER,
        SpiritualPracticeLog.PRACTICE_TYPE_STUDY
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter une session manuelle", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Type de pratique :", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(types) { type ->
                        FilterChip(
                            selected = type == selectedType,
                            onClick = { selectedType = type },
                            label = { Text(type, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { char -> char.isDigit() } },
                    label = { Text("Durée (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre ou sujet") },
                    placeholder = { Text("Ex: Lecture du Livre Sacré, Méditation guidée...") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes personnelles") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minutes = durationText.toIntOrNull() ?: 15
                    onConfirm(selectedType, minutes, title, notes)
                }
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
