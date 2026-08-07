package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SentiersRepository
import com.example.data.model.SpiritualPracticeLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ViewModel dédié au suivi du temps de méditation et de lecture spirituelle quotidien.
 * Permet d'enregistrer des sessions, d'observer les statistiques quotidiennes/hebdomadaires,
 * de calculer la série (streak) de jours consécutifs, et de gérer un minuteur en direct.
 */
class SpiritualPracticeViewModel(
    private val repository: SentiersRepository
) : ViewModel() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayDateString: String = dateFormat.format(Date())

    // Flux principal de tous les enregistrements de la base Room
    val allLogs: StateFlow<List<SpiritualPracticeLog>> = repository.allSpiritualPracticeLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Enregistrements d'aujourd'hui
    val todayLogs: StateFlow<List<SpiritualPracticeLog>> = allLogs.map { logs ->
        logs.filter { it.dateString == todayDateString }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Total de minutes aujourd'hui
    val todayTotalMinutes: StateFlow<Int> = todayLogs.map { logs ->
        logs.sumOf { it.durationMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Minutes de méditation aujourd'hui
    val todayMeditationMinutes: StateFlow<Int> = todayLogs.map { logs ->
        logs.filter { it.practiceType == SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION }
            .sumOf { it.durationMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Minutes de lecture spirituelle aujourd'hui
    val todayReadingMinutes: StateFlow<Int> = todayLogs.map { logs ->
        logs.filter { it.practiceType == SpiritualPracticeLog.PRACTICE_TYPE_READING }
            .sumOf { it.durationMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Série actuelle (streak en jours consécutifs)
    val streakDays: StateFlow<Int> = allLogs.map { logs ->
        calculateStreak(logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Objectif quotidien en minutes (par défaut 20 min)
    private val _dailyGoalMinutes = MutableStateFlow(20)
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    // Type de pratique actuellement sélectionné pour la création ou le minuteur
    private val _selectedType = MutableStateFlow(SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION)
    val selectedType: StateFlow<String> = _selectedType.asStateFlow()

    // --- Gestion du minuteur en direct ---
    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private val _timerElapsedSeconds = MutableStateFlow(0L)
    val timerElapsedSeconds: StateFlow<Long> = _timerElapsedSeconds.asStateFlow()

    private var timerJob: Job? = null

    init {
        // Pré-remplir quelques données de démonstration si la base de données est vide
        viewModelScope.launch {
            allLogs.collect { logs ->
                if (logs.isEmpty()) {
                    seedInitialData()
                }
            }
        }
    }

    fun setSelectedType(type: String) {
        _selectedType.value = type
    }

    fun setDailyGoal(minutes: Int) {
        if (minutes > 0) {
            _dailyGoalMinutes.value = minutes
        }
    }

    /**
     * Démarrer le chronomètre de méditation/lecture
     */
    fun startTimer() {
        if (_isTimerRunning.value) return
        _isTimerRunning.value = true
        timerJob = viewModelScope.launch {
            while (_isTimerRunning.value) {
                delay(1000L)
                _timerElapsedSeconds.value += 1
            }
        }
    }

    /**
     * Mettre en pause le chronomètre
     */
    fun pauseTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
    }

    /**
     * Réinitialiser le chronomètre
     */
    fun resetTimer() {
        pauseTimer()
        _timerElapsedSeconds.value = 0L
    }

    /**
     * Terminer la session chronométrée et l'enregistrer dans Room
     */
    fun finishAndSaveTimerSession(title: String = "", notes: String = "", onSaved: () -> Unit = {}) {
        val elapsedMinutes = Math.max(1, (_timerElapsedSeconds.value / 60).toInt())
        val defaultTitle = if (title.isBlank()) {
            "${_selectedType.value} (${elapsedMinutes} min)"
        } else title

        val log = SpiritualPracticeLog(
            practiceType = _selectedType.value,
            durationMinutes = elapsedMinutes,
            dateString = todayDateString,
            titleOrTopic = defaultTitle,
            notes = notes,
            timestamp = System.currentTimeMillis()
        )

        viewModelScope.launch {
            repository.insertSpiritualPracticeLog(log)
            resetTimer()
            onSaved()
        }
    }

    /**
     * Enregistrer une session manuelle
     */
    fun logPracticeSession(
        type: String,
        durationMinutes: Int,
        title: String,
        notes: String = "",
        dateString: String = todayDateString,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val log = SpiritualPracticeLog(
                practiceType = type,
                durationMinutes = durationMinutes,
                dateString = dateString,
                titleOrTopic = title.ifBlank { "$type ($durationMinutes min)" },
                notes = notes,
                timestamp = System.currentTimeMillis()
            )
            repository.insertSpiritualPracticeLog(log)
            onComplete()
        }
    }

    /**
     * Supprimer un enregistrement
     */
    fun deleteSession(logId: String) {
        viewModelScope.launch {
            repository.deleteSpiritualPracticeLog(logId)
        }
    }

    /**
     * Calcul des jours consécutifs de pratique
     */
    private fun calculateStreak(logs: List<SpiritualPracticeLog>): Int {
        if (logs.isEmpty()) return 0
        val uniqueDates = logs.map { it.dateString }.distinct().sortedDescending()
        
        var streak = 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = java.util.Calendar.getInstance()

        var checkDate = sdf.format(cal.time)
        if (uniqueDates.contains(checkDate)) {
            streak++
            cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
            checkDate = sdf.format(cal.time)
        } else {
            // Vérifier hier si pas aujourd'hui
            cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
            checkDate = sdf.format(cal.time)
            if (!uniqueDates.contains(checkDate)) {
                return 0
            }
        }

        while (uniqueDates.contains(checkDate)) {
            streak++
            cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
            checkDate = sdf.format(cal.time)
        }

        return streak
    }

    private suspend fun seedInitialData() {
        val cal = java.util.Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        val sampleToday = sdf.format(cal.time)

        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val sampleYesterday = sdf.format(cal.time)

        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val sample2DaysAgo = sdf.format(cal.time)

        val samples = listOf(
            SpiritualPracticeLog(
                id = "sample_med_1",
                practiceType = SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION,
                durationMinutes = 15,
                dateString = sampleToday,
                titleOrTopic = "Méditation sur la Gratitude et la Paix",
                notes = "Moment de silence profond au réveil.",
                timestamp = System.currentTimeMillis() - 7200000
            ),
            SpiritualPracticeLog(
                id = "sample_read_1",
                practiceType = SpiritualPracticeLog.PRACTICE_TYPE_READING,
                durationMinutes = 20,
                dateString = sampleToday,
                titleOrTopic = "Lecture : Psaume 23 & Commentaires",
                notes = "Médité sur la confiance divine.",
                timestamp = System.currentTimeMillis() - 3600000
            ),
            SpiritualPracticeLog(
                id = "sample_med_2",
                practiceType = SpiritualPracticeLog.PRACTICE_TYPE_MEDITATION,
                durationMinutes = 25,
                dateString = sampleYesterday,
                titleOrTopic = "Sérénité du soir",
                notes = "Silence guidé de fin de journée.",
                timestamp = System.currentTimeMillis() - 86400000
            ),
            SpiritualPracticeLog(
                id = "sample_read_2",
                practiceType = SpiritualPracticeLog.PRACTICE_TYPE_READING,
                durationMinutes = 30,
                dateString = sample2DaysAgo,
                titleOrTopic = "Lecture spirituelle du matin",
                notes = "Chapitres 1 à 3.",
                timestamp = System.currentTimeMillis() - 172800000
            )
        )

        samples.forEach { repository.insertSpiritualPracticeLog(it) }
    }
}
