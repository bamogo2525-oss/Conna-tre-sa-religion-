package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Delete
import com.example.ui.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class UserBadge { NORMAL, VIP, MODERATOR, HOST }

data class LiveChatMessageData(
    val id: String,
    val author: String,
    val text: String,
    val badge: UserBadge = UserBadge.NORMAL,
    val avatarColor: Color = Color(0xFF3A86EF),
    val timestamp: String = "À l'instant",
    val isDeleted: Boolean = false,
    val isSystemMessage: Boolean = false
)

data class LiveQuestionData(
    val id: String,
    val author: String,
    val badge: UserBadge = UserBadge.NORMAL,
    val avatarColor: Color = Color(0xFF3A86EF),
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val votes: Int = 0,
    val isUpvotedByMe: Boolean = false,
    val isAnswered: Boolean = false
)

data class LiveGiftAlert(val sender: String, val giftName: String, val amount: String, val icon: String)

data class FloatingReactionData(
    val id: String = UUID.randomUUID().toString(),
    val emoji: String,
    val xOffsetDp: Float = (-35..35).random().toFloat(),
    val durationMs: Int = (2200..3400).random(),
    val startSizeDp: Int = (28..42).random()
)

@Composable
fun FloatingReactionItemView(
    reaction: FloatingReactionData,
    onAnimationEnd: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(reaction.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = reaction.durationMs,
                easing = LinearEasing
            )
        )
        onAnimationEnd()
    }

    val currentProgress = progress.value
    val yTranslationDp = (-420).dp * currentProgress
    val swayXDp = (sin(currentProgress * 3.5 * PI) * 22.0).dp + reaction.xOffsetDp.dp
    val alpha = if (currentProgress < 0.75f) 1f else (1f - (currentProgress - 0.75f) / 0.25f)
    val scale = if (currentProgress < 0.2f) (currentProgress / 0.2f) * 1.25f else 1.25f - (currentProgress - 0.2f) * 0.35f

    Text(
        text = reaction.emoji,
        fontSize = reaction.startSizeDp.sp,
        modifier = Modifier
            .offset(x = swayXDp, y = yTranslationDp)
            .graphicsLayer {
                this.alpha = alpha.coerceIn(0f, 1f)
                this.scaleX = scale.coerceIn(0.1f, 1.5f)
                this.scaleY = scale.coerceIn(0.1f, 1.5f)
            }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    var mode by remember { mutableStateOf("watch") } // "watch", "broadcast_setup", "broadcasting"
    var liveTitle by remember { mutableStateOf("Culte de Louange & Enseignement de Paix") }
    var selectedCategory by remember { mutableStateOf("Enseignement") }
    
    // Broadcaster States
    var isMuted by remember { mutableStateOf(false) }
    var isFrontCam by remember { mutableStateOf(true) }
    var isFlashOn by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf("Naturel") }
    var viewerCount by remember { mutableIntStateOf(1420) }
    var liveDurationSeconds by remember { mutableIntStateOf(252) } // 4m 12s
    var isLiveActive by remember { mutableStateOf(true) }
    var showEndSummaryDialog by remember { mutableStateOf(false) }
    
    // Pinned Message State
    var isPinnedMessageVisible by remember { mutableStateOf(true) }
    var pinnedMessageText by remember { mutableStateOf("📌 Bienvenue au direct ! Partagez vos sujets de prière et vos messages de bénédiction.") }

    // Role & Moderation System State
    var currentUserRole by remember { mutableStateOf(UserBadge.HOST) } // Switchable: HOST, MODERATOR, NORMAL
    val moderatorsList = remember { mutableStateListOf("Modérateur Luc") }
    val bannedUsersList = remember { mutableStateListOf<String>() }
    var autoFilterEnabled by remember { mutableStateOf(true) }
    var newModeratorNameInput by remember { mutableStateOf("") }
    var newBannedNameInput by remember { mutableStateOf("") }

    // TikTok Live Setup Enhancement States
    var showTopicDialog by remember { mutableStateOf(false) }
    var liveTopic by remember { mutableStateOf("Étude biblique & Partage d'espérance") }
    var showGoalDialog by remember { mutableStateOf(false) }
    var liveGoal by remember { mutableStateOf("1000 spectateurs en direct") }
    var showBeautyDialog by remember { mutableStateOf(false) }
    var beautyLevel by remember { mutableFloatStateOf(0.7f) }
    var showEffectsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var pollQuestionText by remember { mutableStateOf("Quel sujet de prière souhaitez-vous aborder aujourd'hui ?") }
    var showPromoteDialog by remember { mutableStateOf(false) }
    var showEditTitleDialog by remember { mutableStateOf(false) }

    // Moderation UI Sheets & Dialogs
    var showModerationPanelSheet by remember { mutableStateOf(false) }
    var selectedMessageForModeration by remember { mutableStateOf<LiveChatMessageData?>(null) }
    var moderationToastMessage by remember { mutableStateOf<String?>(null) }

    // Q&A Special Mode State
    var showQnaSheet by remember { mutableStateOf(false) }
    var activeHighlightedQuestionId by remember { mutableStateOf<String?>(null) }
    var qnaFilterTab by remember { mutableIntStateOf(0) } // 0: Top Votes, 1: Récents, 2: Répondues
    var newQuestionInput by remember { mutableStateOf("") }

    val liveQuestions = remember {
        mutableStateListOf(
            LiveQuestionData(
                id = "q1",
                author = "Marie",
                badge = UserBadge.VIP,
                avatarColor = Color(0xFFFFB703),
                text = "Pasteur, comment garder la foi et la paix durant les moments d'épreuves difficiles ?",
                timestampMs = System.currentTimeMillis() - 300000,
                votes = 24,
                isUpvotedByMe = false
            ),
            LiveQuestionData(
                id = "q2",
                author = "Thomas",
                badge = UserBadge.NORMAL,
                avatarColor = Color(0xFF2A9D8F),
                text = "Quel est le sens profond du verset de Philippiens 4:6 dans notre quotidien actuel ?",
                timestampMs = System.currentTimeMillis() - 200000,
                votes = 18,
                isUpvotedByMe = true
            ),
            LiveQuestionData(
                id = "q3",
                author = "Claire",
                badge = UserBadge.VIP,
                avatarColor = Color(0xFF8E44AD),
                text = "Organiserez-vous une séance d'intercession et de prière spéciale la semaine prochaine ?",
                timestampMs = System.currentTimeMillis() - 100000,
                votes = 12,
                isUpvotedByMe = false
            ),
            LiveQuestionData(
                id = "q4",
                author = "Frère Emmanuel",
                badge = UserBadge.NORMAL,
                avatarColor = Color(0xFF27AE60),
                text = "Comment expliquer la grâce divine aux plus jeunes et transmettre ces valeurs à la maison ?",
                timestampMs = System.currentTimeMillis() - 50000,
                votes = 9,
                isUpvotedByMe = false
            )
        )
    }

    fun toggleUpvoteQuestion(questionId: String) {
        val index = liveQuestions.indexOfFirst { it.id == questionId }
        if (index != -1) {
            val item = liveQuestions[index]
            val newUpvoted = !item.isUpvotedByMe
            val newVotes = if (newUpvoted) item.votes + 1 else (item.votes - 1).coerceAtLeast(0)
            liveQuestions[index] = item.copy(votes = newVotes, isUpvotedByMe = newUpvoted)
            moderationToastMessage = if (newUpvoted) "Vote pris en compte ! 👍" else "Vote retiré"
        }
    }

    fun submitQuestion(text: String) {
        if (text.isNotBlank()) {
            val newQ = LiveQuestionData(
                id = System.currentTimeMillis().toString(),
                author = "Moi",
                badge = UserBadge.VIP,
                avatarColor = Color(0xFFFFB703),
                text = text.trim(),
                timestampMs = System.currentTimeMillis(),
                votes = 1,
                isUpvotedByMe = true
            )
            liveQuestions.add(0, newQ)
            newQuestionInput = ""
            moderationToastMessage = "Question soumise avec succès au Q&A ! ❓"
        }
    }

    fun toggleHighlightQuestion(questionId: String) {
        if (activeHighlightedQuestionId == questionId) {
            activeHighlightedQuestionId = null
            moderationToastMessage = "Question retirée de l'écran"
        } else {
            activeHighlightedQuestionId = questionId
            val q = liveQuestions.find { it.id == questionId }
            moderationToastMessage = "Question de ${q?.author ?: ""} épinglée en direct sur la vidéo ! 🎙️"
        }
    }

    fun markQuestionAnswered(questionId: String) {
        val index = liveQuestions.indexOfFirst { it.id == questionId }
        if (index != -1) {
            val item = liveQuestions[index]
            liveQuestions[index] = item.copy(isAnswered = true)
            if (activeHighlightedQuestionId == questionId) {
                activeHighlightedQuestionId = null
            }
            moderationToastMessage = "Question marquée comme répondue ✅"
        }
    }

    fun deleteQuestion(questionId: String) {
        liveQuestions.removeIf { it.id == questionId }
        if (activeHighlightedQuestionId == questionId) {
            activeHighlightedQuestionId = null
        }
        moderationToastMessage = "Question supprimée"
    }

    // Simulated incoming questions from live audience
    LaunchedEffect(isLiveActive) {
        if (isLiveActive) {
            val questionPool = listOf(
                "David" to "Pasteur, qu'indique la Bible concernant le pardon et la réconciliation dans la famille ?",
                "Isabelle" to "Comment prier efficacement lorsque nous ressentons de la fatigue ou des doutes ?",
                "Gabriel" to "Existe-t-il des groupes d'étude biblique en ligne pour la jeunesse ?",
                "Véronique" to "Merci pour ce direct ! Quels Psaumes recommandez-vous de lire le soir ?"
            )
            var qIndex = 0
            while (true) {
                delay(18000L)
                val (author, text) = questionPool[qIndex % questionPool.size]
                if (!bannedUsersList.contains(author)) {
                    val newQ = LiveQuestionData(
                        id = System.currentTimeMillis().toString(),
                        author = author,
                        badge = if (author == "David") UserBadge.VIP else UserBadge.NORMAL,
                        avatarColor = Color(0xFF3A86EF),
                        text = text,
                        timestampMs = System.currentTimeMillis(),
                        votes = (2..6).random()
                    )
                    liveQuestions.add(0, newQ)
                }
                qIndex++
            }
        }
    }

    LaunchedEffect(moderationToastMessage) {
        if (moderationToastMessage != null) {
            delay(3200)
            moderationToastMessage = null
        }
    }

    // Chat & Reactions
    var chatMessage by remember { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var selectedEmojiCategory by remember { mutableIntStateOf(0) }

    val coroutineScope = rememberCoroutineScope()
    val chatListState = rememberLazyListState()

    val chatMessages = remember {
        mutableStateListOf(
            LiveChatMessageData("1", "Pasteur Paul", "Soyez tous les bienvenus dans la présence divine 🙏", UserBadge.HOST, Color(0xFFE63946)),
            LiveChatMessageData("2", "Marie", "Que la grâce du Seigneur repose sur chacun de nous ✨", UserBadge.VIP, Color(0xFFFFB703)),
            LiveChatMessageData("3", "Thomas", "Gloire à Dieu ! C'est si fort ❤️", UserBadge.NORMAL, Color(0xFF2A9D8F)),
            LiveChatMessageData("4", "Modérateur Luc", "Merci de maintenir un climat de respect et de prière.", UserBadge.MODERATOR, Color(0xFF457B9D)),
            LiveChatMessageData("5", "Claire", "Amen amen amen 🕊️", UserBadge.VIP, Color(0xFF8E44AD)),
            LiveChatMessageData("6", "Frère Emmanuel", "Bonjour de Lyon ! En union de prière avec vous tous.", UserBadge.NORMAL, Color(0xFF27AE60))
        )
    }

    // Online Spectators Sheet State
    var showSpectatorsSheet by remember { mutableStateOf(false) }

    // Share Sheet State
    var showShareSheet by remember { mutableStateOf(false) }
    var hasCopiedLink by remember { mutableStateOf(false) }
    var shareCount by remember { mutableIntStateOf(128) }
    val liveShareUrl = "https://foiendirect.app/live/pasteur-paul-829"
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Gifts & Notifications
    var showDonationSheet by remember { mutableStateOf(false) }
    var activeGiftAlert by remember { mutableStateOf<LiveGiftAlert?>(null) }
    var reactionCount by remember { mutableIntStateOf(342) }

    // Floating Reactions State & Trigger Function
    val floatingReactions = remember { mutableStateListOf<FloatingReactionData>() }

    fun triggerFloatingReaction(emoji: String, count: Int = 1) {
        repeat(count) {
            if (floatingReactions.size < 30) {
                floatingReactions.add(
                    FloatingReactionData(
                        emoji = emoji,
                        xOffsetDp = (-40..40).random().toFloat()
                    )
                )
            }
        }
    }

    // Ambient floating reactions simulation from live community
    LaunchedEffect(isLiveActive) {
        if (isLiveActive) {
            val ambientEmojis = listOf("❤️", "🙏", "🔥", "🕊️", "✨", "👏", "💖", "🌟")
            while (true) {
                delay((1200..2800).random().toLong())
                triggerFloatingReaction(ambientEmojis.random())
                reactionCount += (1..3).random()
            }
        }
    }

    // Live Duration Timer
    LaunchedEffect(isLiveActive) {
        if (isLiveActive) {
            while (true) {
                delay(1000)
                liveDurationSeconds++
                if (liveDurationSeconds % 5 == 0) {
                    viewerCount += (-5..15).random()
                }
            }
        }
    }

    // Real-Time Simulated Chat Inflow (Spectators chatting in real-time)
    LaunchedEffect(Unit) {
        val incomingChatPool = listOf(
            Triple("Véronique", "Merci pour ces mots de réconfort !", UserBadge.NORMAL),
            Triple("David", "🙏 Prière pour la paix dans les familles", UserBadge.VIP),
            Triple("Sophie", "Alléluia ! La louange touche mon cœur ❤️", UserBadge.NORMAL),
            Triple("Jean-Marc", "Amen ! Que Dieu bénisse cette assemblée.", UserBadge.VIP),
            Triple("Modérateur Luc", "Pensez à partager le live autour de vous 🕊️", UserBadge.MODERATOR),
            Triple("Isabelle", "Bonjour du Canada ! Merci d'être là.", UserBadge.NORMAL),
            Triple("Gabriel", "Mon âme bénit le Seigneur ✨", UserBadge.NORMAL)
        )
        val colors = listOf(Color(0xFF3A86EF), Color(0xFFFF007F), Color(0xFF00F5D4), Color(0xFF7B2CBF), Color(0xFFFFB703))
        var index = 0
        while (true) {
            delay((2500..4500).random().toLong())
            val sample = incomingChatPool[index % incomingChatPool.size]
            // Skip banned users
            if (!bannedUsersList.contains(sample.first)) {
                val effectiveBadge = if (moderatorsList.contains(sample.first)) UserBadge.MODERATOR else sample.third
                val isFiltered = autoFilterEnabled && (sample.second.contains("spam", ignoreCase = true) || sample.second.contains("insulte", ignoreCase = true))
                if (!isFiltered) {
                    val newMsg = LiveChatMessageData(
                        id = System.currentTimeMillis().toString(),
                        author = sample.first,
                        text = sample.second,
                        badge = effectiveBadge,
                        avatarColor = colors.random()
                    )
                    chatMessages.add(newMsg)
                    index++
                    coroutineScope.launch {
                        chatListState.animateScrollToItem(chatMessages.size - 1)
                    }
                }
            }
        }
    }

    // Floating Gift Alert simulation
    LaunchedEffect(isLiveActive) {
        if (isLiveActive) {
            val gifts = listOf(
                LiveGiftAlert("Paul", "Étoile de Paix", "5.00 €", "⭐"),
                LiveGiftAlert("Sarah", "Cierge de Lumière", "10.00 €", "🕯️"),
                LiveGiftAlert("David", "Offrande d'Amour", "25.00 €", "🎁"),
                LiveGiftAlert("Emma", "Colombe de la Paix", "50.00 €", "🕊️")
            )
            while (true) {
                delay(7000)
                activeGiftAlert = gifts.random()
                delay(3500)
                activeGiftAlert = null
            }
        }
    }

    val formattedTimer = remember(liveDurationSeconds) {
        val mins = liveDurationSeconds / 60
        val secs = liveDurationSeconds % 60
        String.format("%02d:%02d", mins, secs)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        // BACKGROUND CAMERA PREVIEW / STREAM
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (activeFilter == "Sépia Chaleureux") {
                            listOf(Color(0xFF3A2410), Color(0xFF1E1308), Color.Black)
                        } else if (activeFilter == "Éclat") {
                            listOf(Color(0xFF1A2634), Color(0xFF0F172A), Color.Black)
                        } else {
                            listOf(Color(0xFF18181B), Color(0xFF09090B), Color.Black)
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (mode == "broadcasting") Icons.Default.Videocam else Icons.Default.LiveTv,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.15f),
                modifier = Modifier.size(180.dp)
            )

            if (mode == "broadcasting" && isFrontCam) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(10.dp).background(Color(0xFF25D366), CircleShape))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Flux Vidéo Direct • CameraX 1080p 60fps",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // TOP NAVIGATION & MODE SWITCHER BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 44.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                IconButton(
                    onClick = {
                        // Current live report (simulated)
                        viewModel.reportLive("live_active_id") 
                        onBack()
                    },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Flag, contentDescription = "Signaler (Hors contexte)", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
                }
            }

            // Mode Selector Pill (Spectateur vs Studio Broadcaster)
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (mode == "watch") Color.White.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable { mode = "watch" }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Regarder", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (mode != "watch") Color(0xFFE63946) else Color.Transparent)
                            .clickable { mode = if (isLiveActive) "broadcasting" else "broadcast_setup" }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lancer Live", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Spectateurs & Timer Badge (Clickable to view online list)
            if (mode == "broadcasting" || mode == "watch") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color.Red, shape = RoundedCornerShape(6.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(6.dp).background(Color.White, CircleShape))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (mode == "broadcasting") "REC $formattedTimer" else "EN DIRECT",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.clickable { showSpectatorsSheet = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${(viewerCount / 1000.0).let { String.format("%.1fk", it) }}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (showModerationPanelSheet) Color(0xFFFFB703) else Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color(0xFFFFB703)),
                        modifier = Modifier.clickable { showModerationPanelSheet = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = "Modération",
                                tint = if (showModerationPanelSheet) Color.Black else Color(0xFFFFB703),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Modération",
                                color = if (showModerationPanelSheet) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color(0xFF2A9D8F)),
                        modifier = Modifier.clickable { showShareSheet = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Partager",
                                tint = Color(0xFF2A9D8F),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$shareCount",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (showQnaSheet) Color(0xFF3A86EF) else Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color(0xFF3A86EF)),
                        modifier = Modifier.clickable { showQnaSheet = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.Help,
                                contentDescription = "Q&A Mode",
                                tint = if (showQnaSheet) Color.White else Color(0xFF3A86EF),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Q&A (${liveQuestions.count { !it.isAnswered }})",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(40.dp))
            }
        }

        // MODERATION TOAST BANNER
        AnimatedVisibility(
            visible = moderationToastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp)
        ) {
            moderationToastMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1E1E24).copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, Color(0xFFFFB703)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFFFB703), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(msg, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // HIGHLIGHTED QUESTION CARD ON STREAM
        AnimatedVisibility(
            visible = activeHighlightedQuestionId != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 130.dp, start = 16.dp, end = 16.dp)
        ) {
            val highlightedQ = liveQuestions.find { it.id == activeHighlightedQuestionId }
            if (highlightedQ != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.95f),
                    border = BorderStroke(1.5.dp, Color(0xFF3A86EF)),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = CircleShape, color = Color(0xFF3A86EF)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Default.Help, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("QUESTION DU DIRECT 🎙️", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Posée par ${highlightedQ.author}", color = Color(0xFFFFB703), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFB703).copy(alpha = 0.2f)
                                ) {
                                    Text("👍 ${highlightedQ.votes}", color = Color(0xFFFFB703), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = { activeHighlightedQuestionId = null },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Masquer", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "« ${highlightedQ.text} »",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        )

                        if (currentUserRole == UserBadge.HOST || currentUserRole == UserBadge.MODERATOR) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { markQuestionAnswered(highlightedQ.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Marquer comme répondue ✅", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // MODE 1: BROADCAST SETUP SCREEN (TikTok Style Studio Avant-Live)
        if (mode == "broadcast_setup") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                // Top Bar with Close, Title & Modifier Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 80.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { mode = "watch" },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White)
                    }

                    // Live title & edit badge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.clickable { showEditTitleDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFE63946)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.LiveTv, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("live", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                                }
                                Text("Modifier", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                            }
                        }
                    }

                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Recherche", tint = Color.White)
                    }
                }

                // Two action buttons: Ajouter un sujet & Ajouter un objectif
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 150.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color(0xFFFFB703).copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { showTopicDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🌟", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (liveTopic.length > 22) liveTopic.take(20) + "..." else liveTopic,
                                    color = Color(0xFFFFB703),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { showGoalDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🎯", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (liveGoal.length > 20) liveGoal.take(18) + "..." else liveGoal,
                                    color = Color(0xFF25D366),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Grid of Features & Options (TikTok Live Style)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(horizontal = 12.dp, vertical = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Row 1: Retourner, Embellir, Effets, Paramètres, Réduire
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        SetupFeatureItem(
                            icon = Icons.Default.Cameraswitch,
                            label = "Retourner",
                            onClick = { isFrontCam = !isFrontCam; moderationToastMessage = if (isFrontCam) "Caméra avant activée" else "Caméra arrière activée" }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.AutoFixHigh,
                            label = "Embellir",
                            onClick = { showBeautyDialog = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.Mood,
                            label = "Effets",
                            onClick = { showEffectsDialog = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.Settings,
                            label = "Paramètres",
                            onClick = { showSettingsDialog = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.AspectRatio,
                            label = "Réduire",
                            onClick = { moderationToastMessage = "Mode plein écran adapté" }
                        )
                    }

                    // Row 2: Tableaux, Partager, Centre Live, Activités, Abonnements
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        SetupFeatureItem(
                            icon = Icons.Default.Dashboard,
                            label = "Tableaux",
                            onClick = { moderationToastMessage = "Tableau d'étude & versets épinglés" }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.Share,
                            label = "Partager",
                            onClick = { showShareSheet = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.Analytics,
                            label = "Centre Live",
                            onClick = { showModerationPanelSheet = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.LocalActivity,
                            label = "Activités",
                            onClick = { showPollDialog = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.CardMembership,
                            label = "Abonnements",
                            onClick = { moderationToastMessage = "Mode abonnés activé pour la communauté" }
                        )
                    }

                    // Row 3: Prospects, Sondage, Promouvoir
                    Row(
                        modifier = Modifier.fillMaxWidth(0.7f)
                            .align(Alignment.CenterHorizontally),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        SetupFeatureItem(
                            icon = Icons.Default.PersonSearch,
                            label = "Prospects",
                            onClick = { showSpectatorsSheet = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.Poll,
                            label = "Sondage",
                            onClick = { showPollDialog = true }
                        )
                        SetupFeatureItem(
                            icon = Icons.Default.Campaign,
                            label = "Promouvoir",
                            onClick = { showPromoteDialog = true }
                        )
                    }
                }

                // Bottom CTA Button: "Démarrer le LIVE" & Device Camera Indicator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = {
                            mode = "broadcasting"
                            isLiveActive = true
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE63946)),
                        shape = RoundedCornerShape(28.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Démarrer le LIVE",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Appareil photo de l'appareil",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // GIFT ALERT NOTIFICATION OVERLAY
        AnimatedVisibility(
            visible = activeGiftAlert != null && (mode == "broadcasting" || mode == "watch"),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 95.dp)
        ) {
            activeGiftAlert?.let { alert ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF2A9D8F),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(alert.icon, fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("${alert.sender} a offert ${alert.giftName} !", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Don de ${alert.amount} à la communauté", color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // FLOATING REACTION ANIMATION OVERLAY LAYER (Floating hearts, praying hands, doves, stars)
        if (mode == "broadcasting" || mode == "watch") {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 120.dp, end = 20.dp)
                    .width(120.dp)
                    .height(480.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                floatingReactions.forEach { reaction ->
                    key(reaction.id) {
                        FloatingReactionItemView(
                            reaction = reaction,
                            onAnimationEnd = {
                                floatingReactions.remove(reaction)
                            }
                        )
                    }
                }
            }

            // INTERACTIVE FLOATING REACTION LAUNCHER STACK
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 165.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick Reaction Floating Tap Buttons
                val quickFloatingEmojis = listOf(
                    "❤️" to Color(0xFFE63946),
                    "🙏" to Color(0xFFFFB703),
                    "🔥" to Color(0xFFFF70A6),
                    "🕊️" to Color(0xFF2A9D8F),
                    "✨" to Color(0xFF9D4EDD)
                )

                quickFloatingEmojis.forEach { (emoji, accentColor) ->
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .clickable {
                                reactionCount++
                                triggerFloatingReaction(emoji, 3)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 18.sp)
                        }
                    }
                }

                // Main Burst Heart Reaction FAB
                FloatingActionButton(
                    onClick = {
                        reactionCount += (2..5).random()
                        triggerFloatingReaction("❤️", 3)
                        triggerFloatingReaction("💖", 2)
                        triggerFloatingReaction("🙏", 1)
                    },
                    containerColor = Color(0xFFE63946),
                    contentColor = Color.White,
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Favorite, contentDescription = "Réagir", modifier = Modifier.size(20.dp))
                        Text(if (reactionCount > 999) String.format("%.1fk", reactionCount/1000.0) else "$reactionCount", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // CHAT OVERLAY & BOTTOM MESSAGING MODULE
        if (mode == "broadcasting" || mode == "watch") {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // PINNED MESSAGE BANNER
                if (isPinnedMessageVisible) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E1E24).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, Color(0xFFFFB703).copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pinnedMessageText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                            IconButton(
                                onClick = { isPinnedMessageVisible = false },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Masquer", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                // LIVE MESSAGING STREAM CONTAINER
                Box(
                    modifier = Modifier
                        .height(210.dp)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(chatMessages, key = { it.id }) { item ->
                            val effectiveBadge = when {
                                item.author == "Pasteur Paul" -> UserBadge.HOST
                                moderatorsList.contains(item.author) -> UserBadge.MODERATOR
                                else -> item.badge
                            }
                            LiveChatMessageRow(
                                data = item.copy(badge = effectiveBadge),
                                isBanned = bannedUsersList.contains(item.author),
                                onMessageClick = {
                                    selectedMessageForModeration = item.copy(badge = effectiveBadge)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // EXPANDABLE EMOJI SELECTOR PANEL
                AnimatedVisibility(
                    visible = showEmojiPicker,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val categories = listOf(
                        "🙏 Prière & Foi" to listOf("🙏", "🕊️", "❤️", "✨", "🔥", "⛪", "📖", "🕯️", "✝️", "🤲"),
                        "🙌 Louange & Joie" to listOf("🙌", "👏", "🎉", "🤩", "😇", "💖", "🌟", "🎶", "🎺", "😁"),
                        "🤝 Amour & Paix" to listOf("🤝", "🤗", "💯", "🌺", "👑", "🌈", "☀️", "🛡️", "💎", "⭐")
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1E1E24).copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, Color(0xFFFFB703).copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Panel Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("😀 Sélecteur d'Émojis Rapide", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                IconButton(
                                    onClick = { showEmojiPicker = false },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Category Selector Chips
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(categories.size) { index ->
                                    val isSelected = selectedEmojiCategory == index
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedEmojiCategory = index },
                                        label = { Text(categories[index].first, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFFFFB703),
                                            selectedLabelColor = Color.Black,
                                            containerColor = Color.White.copy(alpha = 0.1f),
                                            labelColor = Color.White
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = Color.White.copy(alpha = 0.2f),
                                            selectedBorderColor = Color(0xFFFFB703)
                                        ),
                                        shape = CircleShape
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Emoji Grid / Selector Row
                            val activeEmojis = categories.getOrNull(selectedEmojiCategory)?.second ?: emptyList()
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(activeEmojis) { emoji ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.1f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                        modifier = Modifier.clickable {
                                            chatMessage += emoji
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(emoji, fontSize = 22.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Direct Instant Emoji Send Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Touchez pour ajouter au texte, ou envoyez un émoji instantané :",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 10.sp
                                )
                                TextButton(
                                    onClick = {
                                        val sampleEmoji = activeEmojis.random()
                                        val newMsg = LiveChatMessageData(
                                            id = System.currentTimeMillis().toString(),
                                            author = "Moi",
                                            text = sampleEmoji,
                                            badge = UserBadge.VIP,
                                            avatarColor = Color(0xFFFFB703)
                                        )
                                        chatMessages.add(newMsg)
                                        coroutineScope.launch {
                                            chatListState.animateScrollToItem(chatMessages.size - 1)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Envoi émoji 🚀", color = Color(0xFFFFB703), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // QUICK EMOJI REACTION CHIPS ROW
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Surface(
                            shape = CircleShape,
                            color = if (showEmojiPicker) Color(0xFFFFB703) else Color.Black.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, Color(0xFFFFB703)),
                            modifier = Modifier.clickable { showEmojiPicker = !showEmojiPicker }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.AddReaction,
                                    contentDescription = "Émojis",
                                    tint = if (showEmojiPicker) Color.Black else Color(0xFFFFB703),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (showEmojiPicker) "Masquer" else "😀 Émojis",
                                    color = if (showEmojiPicker) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val quickPills = listOf("🙏 Amen", "❤️ Gloire à Dieu", "✨ Alléluia", "🕊️ Paix", "👏 Bravo", "🔥 Puissant")
                    items(quickPills) { pill ->
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier.clickable {
                                val extractedEmoji = pill.takeWhile { !it.isWhitespace() }
                                triggerFloatingReaction(if (extractedEmoji.isNotEmpty()) extractedEmoji else "❤️", 2)
                                reactionCount++
                                val newMsg = LiveChatMessageData(
                                    id = System.currentTimeMillis().toString(),
                                    author = "Moi",
                                    text = pill,
                                    badge = UserBadge.VIP,
                                    avatarColor = Color(0xFFFFB703)
                                )
                                chatMessages.add(newMsg)
                                coroutineScope.launch {
                                    chatListState.animateScrollToItem(chatMessages.size - 1)
                                }
                            }
                        ) {
                            Text(
                                text = pill,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // BOTTOM MESSAGING INPUT & ACTION BAR
                if (mode == "broadcasting") {
                    // Broadcaster action bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { isMuted = !isMuted },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(if (isMuted) Icons.Default.MicOff else Icons.Default.Mic, contentDescription = "Micro", tint = if (isMuted) Color.Red else Color.White)
                            }
                            IconButton(
                                onClick = { isFrontCam = !isFrontCam },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(Icons.Default.Cameraswitch, contentDescription = "Caméra", tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    activeFilter = when (activeFilter) {
                                        "Naturel" -> "Sépia Chaleureux"
                                        "Sépia Chaleureux" -> "Éclat"
                                        else -> "Naturel"
                                    }
                                },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = "Filtre", tint = Color.Yellow)
                            }
                            IconButton(
                                onClick = { showShareSheet = true },
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Partager", tint = Color(0xFF2A9D8F))
                            }
                        }

                        Button(
                            onClick = {
                                isLiveActive = false
                                showEndSummaryDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("ARRET DU LIVE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                } else {
                    // Spectator messaging input bar
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = chatMessage,
                            onValueChange = { chatMessage = it },
                            placeholder = { Text("Échanger en direct...", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Black.copy(alpha = 0.6f),
                                unfocusedContainerColor = Color.Black.copy(alpha = 0.6f),
                                focusedBorderColor = Color(0xFFE63946),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            leadingIcon = {
                                IconButton(onClick = { showEmojiPicker = !showEmojiPicker }) {
                                    Icon(
                                        imageVector = Icons.Default.AddReaction,
                                        contentDescription = "Émojis",
                                        tint = if (showEmojiPicker) Color(0xFFFFB703) else Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (chatMessage.isNotBlank()) {
                                            val newMsg = LiveChatMessageData(
                                                id = System.currentTimeMillis().toString(),
                                                author = "Moi",
                                                text = chatMessage,
                                                badge = UserBadge.VIP,
                                                avatarColor = Color(0xFFFFB703)
                                            )
                                            chatMessages.add(newMsg)
                                            chatMessage = ""
                                            coroutineScope.launch {
                                                chatListState.animateScrollToItem(chatMessages.size - 1)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Envoyer", tint = Color.White)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { showShareSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                .border(1.dp, Color(0xFF2A9D8F).copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Partager", tint = Color(0xFF2A9D8F))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { showDonationSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                .border(1.dp, Color(0xFFFFB703).copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Default.CardGiftcard, contentDescription = "Offrande", tint = Color(0xFFFFB703))
                        }
                    }
                }
            }
        }

        // ONLINE SPECTATORS LIST SHEET (With Moderation Actions)
        if (showSpectatorsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSpectatorsSheet = false },
                containerColor = Color(0xFF1E1E24)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = Color(0xFF25D366))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Spectateurs en ligne ($viewerCount)", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Surface(shape = CircleShape, color = Color(0xFF25D366).copy(alpha = 0.2f)) {
                            Text("En direct", color = Color(0xFF25D366), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Gestions des rôles et membres de la communauté :", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))

                    val onlineUsers = listOf(
                        Triple("Pasteur Paul", UserBadge.HOST, "Hôte du direct"),
                        Triple("Modérateur Luc", UserBadge.MODERATOR, "Modérateur"),
                        Triple("Marie", UserBadge.VIP, "Abonné VIP ⭐"),
                        Triple("Claire", UserBadge.VIP, "Abonné VIP ⭐"),
                        Triple("Thomas", UserBadge.NORMAL, "Spectateur"),
                        Triple("Frère Emmanuel", UserBadge.NORMAL, "Spectateur"),
                        Triple("Véronique", UserBadge.NORMAL, "Spectateur")
                    )

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(onlineUsers) { (name, defaultBadge, defaultRole) ->
                            val isMod = moderatorsList.contains(name) || defaultBadge == UserBadge.MODERATOR
                            val isHost = name == "Pasteur Paul" || defaultBadge == UserBadge.HOST
                            val isBanned = bannedUsersList.contains(name)

                            val effectiveBadge = when {
                                isHost -> UserBadge.HOST
                                isMod -> UserBadge.MODERATOR
                                else -> defaultBadge
                            }

                            val roleText = when {
                                isBanned -> "Banni de la session 🚫"
                                isHost -> "Hôte principal 👑"
                                isMod -> "Modérateur actif 🛡️"
                                else -> defaultRole
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isBanned) Color.Red.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, if (isBanned) Color.Red.copy(alpha = 0.4f) else Color.Transparent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(
                                                when {
                                                    isBanned -> Color.Gray
                                                    effectiveBadge == UserBadge.HOST -> Color(0xFFE63946)
                                                    effectiveBadge == UserBadge.MODERATOR -> Color(0xFF457B9D)
                                                    effectiveBadge == UserBadge.VIP -> Color(0xFFFFB703)
                                                    else -> Color(0xFF2A9D8F)
                                                },
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(name.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(roleText, color = if (isBanned) Color.Red else Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                                    }

                                    // Inline Moderation Controls for Host / Moderators
                                    if (!isHost && (currentUserRole == UserBadge.HOST || currentUserRole == UserBadge.MODERATOR)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (currentUserRole == UserBadge.HOST) {
                                                IconButton(
                                                    onClick = {
                                                        if (moderatorsList.contains(name)) {
                                                            moderatorsList.remove(name)
                                                            moderationToastMessage = "$name n'est plus Modérateur 🛡️"
                                                        } else {
                                                            moderatorsList.add(name)
                                                            moderationToastMessage = "$name a été nommé Modérateur 🛡️"
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isMod) Icons.Default.PersonRemove else Icons.Default.PersonAdd,
                                                        contentDescription = "Modérateur",
                                                        tint = if (isMod) Color(0xFFFFB703) else Color.White.copy(alpha = 0.7f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    if (isBanned) {
                                                        bannedUsersList.remove(name)
                                                        moderationToastMessage = "$name a été débanni"
                                                    } else {
                                                        bannedUsersList.add(name)
                                                        moderationToastMessage = "$name banni du live 🚫"
                                                    }
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Block,
                                                    contentDescription = "Bannir",
                                                    tint = if (isBanned) Color(0xFF25D366) else Color(0xFFE63946),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        // FULL MODERATION CONTROL CENTER SHEET
        if (showModerationPanelSheet) {
            ModalBottomSheet(
                onDismissRequest = { showModerationPanelSheet = false },
                containerColor = Color(0xFF1E1E24)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .heightIn(max = 520.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFFFB703), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Centre de Modération Live", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Gestion des rôles, filtres et bannissements", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = { showModerationPanelSheet = false }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // SECTION 1: Active Role Switcher (Simulate being Host, Mod, or Viewer)
                    Text("Votre rôle actif dans ce live :", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            UserBadge.HOST to "👑 Hôte / Créateur",
                            UserBadge.MODERATOR to "🛡️ Modérateur",
                            UserBadge.NORMAL to "👤 Spectateur"
                        ).forEach { (roleBadge, roleLabel) ->
                            val isSelected = currentUserRole == roleBadge
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    currentUserRole = roleBadge
                                    moderationToastMessage = "Rôle actif changé : $roleLabel"
                                },
                                label = { Text(roleLabel, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (roleBadge) {
                                        UserBadge.HOST -> Color(0xFFE63946)
                                        UserBadge.MODERATOR -> Color(0xFF457B9D)
                                        else -> Color(0xFFFFB703)
                                    },
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White.copy(alpha = 0.1f),
                                    labelColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 2: Automated AI Filter Toggle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFFFFB703), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Filtre IA Anti-Spam & Insultes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Text("Bloque automatiquement les messages inappropriés.", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                            }
                            Switch(
                                checked = autoFilterEnabled,
                                onCheckedChange = {
                                    autoFilterEnabled = it
                                    moderationToastMessage = if (it) "Filtre automatique activé 🛡️" else "Filtre désactivé"
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFFB703), checkedTrackColor = Color(0xFFFFB703).copy(alpha = 0.4f))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 3: Appointed Moderators Management
                    Text("Modérateurs nommés (${moderatorsList.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))

                    // Input to add a new moderator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newModeratorNameInput,
                            onValueChange = { newModeratorNameInput = it },
                            placeholder = { Text("Nom de l'utilisateur...", fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                                focusedBorderColor = Color(0xFF457B9D),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (newModeratorNameInput.isNotBlank()) {
                                    moderatorsList.add(newModeratorNameInput.trim())
                                    moderationToastMessage = "${newModeratorNameInput.trim()} nommé Modérateur 🛡️"
                                    newModeratorNameInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF457B9D)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("+ Nommer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(moderatorsList) { modName ->
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF457B9D).copy(alpha = 0.3f),
                                border = BorderStroke(1.dp, Color(0xFF457B9D))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("🛡️ $modName", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            moderatorsList.remove(modName)
                                            moderationToastMessage = "$modName n'est plus modérateur"
                                        },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Retirer", tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // SECTION 4: Banned Users Management
                    Text("Utilisateurs bannis (${bannedUsersList.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newBannedNameInput,
                            onValueChange = { newBannedNameInput = it },
                            placeholder = { Text("Nom à bannir du live...", fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                                focusedBorderColor = Color(0xFFE63946),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (newBannedNameInput.isNotBlank()) {
                                    val nameToBan = newBannedNameInput.trim()
                                    bannedUsersList.add(nameToBan)
                                    chatMessages.add(
                                        LiveChatMessageData(
                                            id = System.currentTimeMillis().toString(),
                                            author = "Système",
                                            text = "🚫 $nameToBan a été banni du live par la modération.",
                                            isSystemMessage = true
                                        )
                                    )
                                    moderationToastMessage = "$nameToBan banni de la session 🚫"
                                    newBannedNameInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE63946)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("🚫 Bannir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (bannedUsersList.isEmpty()) {
                        Text("Aucun utilisateur banni pour le moment.", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(bannedUsersList) { bannedName ->
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Red.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("🚫 $bannedName", color = Color.White, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        TextButton(
                                            onClick = {
                                                bannedUsersList.remove(bannedName)
                                                moderationToastMessage = "$bannedName débanni"
                                            },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text("Débannir", color = Color(0xFF25D366), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // SELECTED MESSAGE MODERATION BOTTOM SHEET
        if (selectedMessageForModeration != null) {
            val msgData = selectedMessageForModeration!!
            ModalBottomSheet(
                onDismissRequest = { selectedMessageForModeration = null },
                containerColor = Color(0xFF1E1E24)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFFFB703))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Modération du Message", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { selectedMessageForModeration = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Preview of the selected message
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(msgData.author, fontWeight = FontWeight.Bold, color = Color(0xFFFFB703), fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                when (msgData.badge) {
                                    UserBadge.HOST -> Surface(shape = CircleShape, color = Color(0xFFE63946)) { Text("Hôte 👑", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp)) }
                                    UserBadge.MODERATOR -> Surface(shape = CircleShape, color = Color(0xFF457B9D)) { Text("Modérateur 🛡️", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp)) }
                                    UserBadge.VIP -> Surface(shape = CircleShape, color = Color(0xFFFFB703)) { Text("VIP ⭐", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp)) }
                                    else -> {}
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(msgData.text, color = Color.White, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Actions (Rôle actif: ${when (currentUserRole) { UserBadge.HOST -> "Créateur/Hôte 👑"; UserBadge.MODERATOR -> "Modérateur 🛡️"; else -> "Spectateur 👤" }}) :", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Medium)

                    Spacer(modifier = Modifier.height(10.dp))

                    if (currentUserRole == UserBadge.HOST || currentUserRole == UserBadge.MODERATOR) {
                        // Action 1: Delete message
                        Button(
                            onClick = {
                                val idx = chatMessages.indexOfFirst { it.id == msgData.id }
                                if (idx != -1) {
                                    chatMessages[idx] = chatMessages[idx].copy(isDeleted = true, text = "Message supprimé par la modération")
                                }
                                moderationToastMessage = "Message de ${msgData.author} supprimé 🗑️"
                                selectedMessageForModeration = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE63946)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Supprimer ce message", fontWeight = FontWeight.Bold)
                        }

                        // Action 2: Pin message
                        OutlinedButton(
                            onClick = {
                                pinnedMessageText = "📌 ${msgData.author} : ${msgData.text}"
                                isPinnedMessageVisible = true
                                moderationToastMessage = "Message épinglé en direct 📌"
                                selectedMessageForModeration = null
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFFFB703)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null, tint = Color(0xFFFFB703), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Épingler ce message en haut", color = Color.White)
                        }

                        // Action 3: Nommer / Retirer modérateur (Host only)
                        if (currentUserRole == UserBadge.HOST && msgData.author != "Pasteur Paul") {
                            val isAlreadyMod = moderatorsList.contains(msgData.author)
                            OutlinedButton(
                                onClick = {
                                    if (isAlreadyMod) {
                                        moderatorsList.remove(msgData.author)
                                        moderationToastMessage = "${msgData.author} n'est plus modérateur 🛡️"
                                    } else {
                                        moderatorsList.add(msgData.author)
                                        moderationToastMessage = "${msgData.author} a été nommé Modérateur 🛡️!"
                                    }
                                    selectedMessageForModeration = null
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF457B9D)),
                                border = BorderStroke(1.dp, Color(0xFF457B9D)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Icon(if (isAlreadyMod) Icons.Default.PersonRemove else Icons.Default.PersonAdd, contentDescription = null, tint = Color(0xFF457B9D), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isAlreadyMod) "Retirer le rôle Modérateur" else "Nommer Modérateur 🛡️", color = Color.White)
                            }
                        }

                        // Action 4: Ban / Unban user
                        if (msgData.author != "Pasteur Paul") {
                            val isBanned = bannedUsersList.contains(msgData.author)
                            Button(
                                onClick = {
                                    if (isBanned) {
                                        bannedUsersList.remove(msgData.author)
                                        moderationToastMessage = "${msgData.author} a été débanni"
                                    } else {
                                        bannedUsersList.add(msgData.author)
                                        chatMessages.add(
                                            LiveChatMessageData(
                                                id = System.currentTimeMillis().toString(),
                                                author = "Système",
                                                text = "🚫 ${msgData.author} a été banni du live par la modération.",
                                                isSystemMessage = true
                                            )
                                        )
                                        moderationToastMessage = "${msgData.author} a été banni de la session 🚫"
                                    }
                                    selectedMessageForModeration = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isBanned) Color(0xFF25D366) else Color.DarkGray),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isBanned) "Débannir l'utilisateur" else "Bannir cet utilisateur du live 🚫", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // Spectator report action
                        Button(
                            onClick = {
                                moderationToastMessage = "Message signalé aux modérateurs 🚩"
                                selectedMessageForModeration = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB703)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Report, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Signaler ce message inapproprié", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        // SPECTATOR DONATION / GIFT SHEET
        if (showDonationSheet) {
            ModalBottomSheet(
                onDismissRequest = { showDonationSheet = false },
                containerColor = Color(0xFF1E1E24)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Offrande & Soutien au Direct", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Soutenez le créateur spirituel pendant son live vidéo.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("2 €" to "⭐ Étoile", "5 €" to "🕯️ Cierge", "10 €" to "🎁 Cadeau", "20 €" to "🕊️ Colombe").forEach { (amt, gift) ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        activeGiftAlert = LiveGiftAlert("Vous", gift, amt, gift.take(2))
                                        showDonationSheet = false
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, Color(0xFFFFB703).copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(gift.take(2), fontSize = 20.sp)
                                    Text(amt, color = Color(0xFFFFB703), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // LIVE SHARE BOTTOM SHEET
        if (showShareSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showShareSheet = false
                    hasCopiedLink = false
                },
                containerColor = Color(0xFF1E1E24)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF2A9D8F).copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, Color(0xFF2A9D8F))
                            ) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = null,
                                    tint = Color(0xFF2A9D8F),
                                    modifier = Modifier.padding(8.dp).size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Partager ce Live 🚀",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Invitez vos proches à rejoindre le culte en direct",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        IconButton(onClick = { showShareSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // LIVE LINK COPY CARD
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Link,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB703),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "Lien direct de la vidéo",
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        liveShareUrl,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    hasCopiedLink = true
                                    shareCount++
                                    moderationToastMessage = "Lien du live copié dans le presse-papiers ! 📋"
                                    triggerFloatingReaction("✨", 2)
                                    // Add notice in live chat
                                    chatMessages.add(
                                        LiveChatMessageData(
                                            id = System.currentTimeMillis().toString(),
                                            author = "Système",
                                            text = "🔗 Un membre vient de copier et partager le lien du live !",
                                            isSystemMessage = true
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (hasCopiedLink) Color(0xFF25D366) else Color(0xFFFFB703)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    if (hasCopiedLink) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = if (hasCopiedLink) Color.White else Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (hasCopiedLink) "Copié !" else "Copier",
                                    color = if (hasCopiedLink) Color.White else Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        "Partager directement sur vos réseaux sociaux :",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // SOCIAL PLATFORMS LIST
                    val sharePlatforms = listOf(
                        Triple("WhatsApp", Color(0xFF25D366), "💬"),
                        Triple("Facebook", Color(0xFF1877F2), "📘"),
                        Triple("X / Twitter", Color(0xFF1DA1F2), "🐦"),
                        Triple("Telegram", Color(0xFF229ED9), "✈️"),
                        Triple("SMS Message", Color(0xFF8E44AD), "✉️"),
                        Triple("Plus...", Color(0xFFE63946), "📲")
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(sharePlatforms) { (name, brandColor, emoji) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = brandColor.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, brandColor.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .width(95.dp)
                                    .clickable {
                                        shareCount++
                                        triggerFloatingReaction("❤️", 3)
                                        moderationToastMessage = "Partage lancé sur $name ! 🚀"
                                        
                                        val shareText = "Rejoins le culte en direct avec $liveTitle sur FoiEnDirect 🕊️✨\nRegarder maintenant: $liveShareUrl"
                                        
                                        try {
                                            val sendIntent = android.content.Intent().apply {
                                                action = android.content.Intent.ACTION_SEND
                                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            val shareIntent = android.content.Intent.createChooser(sendIntent, "Partager le live $liveTitle via")
                                            context.startActivity(shareIntent)
                                        } catch (e: Exception) {
                                            // Fallback
                                        }
                                    }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(brandColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(emoji, fontSize = 18.sp)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        name,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // ACTION: ANNOUNCE IN LIVE CHAT
                    Button(
                        onClick = {
                            shareCount++
                            triggerFloatingReaction("🙏", 3)
                            triggerFloatingReaction("❤️", 2)
                            val newMsg = LiveChatMessageData(
                                id = System.currentTimeMillis().toString(),
                                author = "Moi",
                                text = "📢 J'ai partagé le live ! Rejoignez-nous nombreux dans la prière 🙌✨",
                                badge = UserBadge.VIP,
                                avatarColor = Color(0xFFFFB703)
                            )
                            chatMessages.add(newMsg)
                            coroutineScope.launch {
                                chatListState.animateScrollToItem(chatMessages.size - 1)
                            }
                            moderationToastMessage = "Message de partage publié dans le chat ! 📢"
                            showShareSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A9D8F)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Annoncer mon partage dans le chat 💬", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Q&A SPECIAL MODE BOTTOM SHEET
        if (showQnaSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQnaSheet = false },
                containerColor = Color(0xFF1E1E24)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Help, contentDescription = null, tint = Color(0xFF3A86EF), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Mode Q&A Direct ❓", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Posez vos questions et votez pour les plus pertinentes", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                            }
                        }

                        IconButton(onClick = { showQnaSheet = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Input Row to Submit Question
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newQuestionInput,
                            onValueChange = { newQuestionInput = it },
                            placeholder = { Text("Posez votre question à l'orateur...", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                                focusedBorderColor = Color(0xFF3A86EF),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { submitQuestion(newQuestionInput) },
                            enabled = newQuestionInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3A86EF)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Envoyer", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tabs (0: Top Votes, 1: Récents, 2: Répondues)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tabs = listOf("🔥 Top Votes", "⏱️ Récents", "✅ Répondues (${liveQuestions.count { it.isAnswered }})")
                        tabs.forEachIndexed { idx, label ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (qnaFilterTab == idx) Color(0xFF3A86EF) else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, if (qnaFilterTab == idx) Color(0xFF3A86EF) else Color.White.copy(alpha = 0.15f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { qnaFilterTab = idx }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = if (qnaFilterTab == idx) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Filtered list
                    val filteredQList = when (qnaFilterTab) {
                        0 -> liveQuestions.filter { !it.isAnswered }.sortedByDescending { it.votes }
                        1 -> liveQuestions.filter { !it.isAnswered }.sortedByDescending { it.timestampMs }
                        else -> liveQuestions.filter { it.isAnswered }.sortedByDescending { it.timestampMs }
                    }

                    if (filteredQList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (qnaFilterTab == 2) "Aucune question marquée comme répondue." else "Soyez le premier à poser une question ! ❓",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.heightIn(max = 380.dp)
                        ) {
                            items(filteredQList, key = { it.id }) { q ->
                                val isHighlighted = activeHighlightedQuestionId == q.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isHighlighted) Color(0xFF3A86EF).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(
                                        width = if (isHighlighted) 1.5.dp else 1.dp,
                                        color = if (isHighlighted) Color(0xFF3A86EF) else Color.White.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .background(q.avatarColor, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(q.author.take(1), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(q.author, color = Color(0xFFFFB703), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                if (q.badge == UserBadge.VIP) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Surface(shape = CircleShape, color = Color(0xFFFFB703)) {
                                                        Text("VIP ⭐", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                                                    }
                                                }
                                            }

                                            // Upvote Button
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (q.isUpvotedByMe) Color(0xFFFFB703) else Color.White.copy(alpha = 0.1f),
                                                border = BorderStroke(1.dp, Color(0xFFFFB703).copy(alpha = 0.6f)),
                                                modifier = Modifier.clickable { toggleUpvoteQuestion(q.id) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.ThumbUp,
                                                        contentDescription = "Vote",
                                                        tint = if (q.isUpvotedByMe) Color.Black else Color(0xFFFFB703),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        "${q.votes}",
                                                        color = if (q.isUpvotedByMe) Color.Black else Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(q.text, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Creator Quick Actions (Host or Moderator)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (q.isAnswered) {
                                                Text("✅ Répondu", color = Color(0xFF25D366), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            } else {
                                                Text("⏳ En attente", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                                            }

                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (currentUserRole == UserBadge.HOST || currentUserRole == UserBadge.MODERATOR) {
                                                    OutlinedButton(
                                                        onClick = { toggleHighlightQuestion(q.id) },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                        border = BorderStroke(1.dp, if (isHighlighted) Color(0xFF3A86EF) else Color.White.copy(alpha = 0.3f)),
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Icon(Icons.Default.LiveTv, contentDescription = null, tint = if (isHighlighted) Color(0xFF3A86EF) else Color.White, modifier = Modifier.size(12.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(if (isHighlighted) "Retirer vidéo" else "Afficher sur vidéo 🎙️", fontSize = 10.sp)
                                                    }

                                                    if (!q.isAnswered) {
                                                        Button(
                                                            onClick = { markQuestionAnswered(q.id) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                                            shape = RoundedCornerShape(8.dp),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Text("Répondu ✅", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }

                                                    IconButton(
                                                        onClick = { deleteQuestion(q.id) },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        // POST-LIVE SUMMARY DIALOG
        if (showEndSummaryDialog) {
            AlertDialog(
                onDismissRequest = {
                    showEndSummaryDialog = false
                    mode = "broadcast_setup"
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF25D366))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bilan du Live Direct")
                    }
                },
                text = {
                    Column {
                        Text("Félicitations ! Votre diffusion est terminée.", fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("• Spectateurs max : 1 840", fontWeight = FontWeight.Bold)
                                Text("• Durée du live : $formattedTimer", fontWeight = FontWeight.Bold)
                                Text("• Dons récoltés : 125,00 €", fontWeight = FontWeight.Bold, color = Color(0xFF25D366))
                                Text("• Nouveaux abonnés VIP : +14", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showEndSummaryDialog = false
                            mode = "broadcast_setup"
                        }
                    ) {
                        Text("Fermer et retourner au Studio")
                    }
                }
            )
        }

        // TIKTOK LIVE SETUP INTERACTIVE DIALOGS
        if (showEditTitleDialog) {
            AlertDialog(
                onDismissRequest = { showEditTitleDialog = false },
                title = { Text("Titre du Live", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Définissez un titre attrayant pour la communauté :", fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = liveTitle,
                            onValueChange = { liveTitle = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { showEditTitleDialog = false }) { Text("Valider") }
                }
            )
        }

        if (showTopicDialog) {
            AlertDialog(
                onDismissRequest = { showTopicDialog = false },
                title = { Text("Ajouter un sujet", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Quel est le sujet principal de votre diffusion direct ?", fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = liveTopic,
                            onValueChange = { liveTopic = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { showTopicDialog = false }) { Text("Enregistrer") }
                }
            )
        }

        if (showGoalDialog) {
            AlertDialog(
                onDismissRequest = { showGoalDialog = false },
                title = { Text("Ajouter un objectif Live", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Définissez l'objectif de spectateurs ou de dons :", fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = liveGoal,
                            onValueChange = { liveGoal = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { showGoalDialog = false }) { Text("Fixer l'objectif") }
                }
            )
        }

        if (showBeautyDialog) {
            AlertDialog(
                onDismissRequest = { showBeautyDialog = false },
                title = { Text("Filtres & Embellissement ✦", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Niveau de lissage et clarté du visage : ${(beautyLevel * 100).toInt()}%", fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = beautyLevel,
                            onValueChange = { beautyLevel = it },
                            valueRange = 0f..1f
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { showBeautyDialog = false; moderationToastMessage = "Filtres visuels appliqués" }) { Text("Appliquer") }
                }
            )
        }

        if (showEffectsDialog) {
            AlertDialog(
                onDismissRequest = { showEffectsDialog = false },
                title = { Text("Effets & Arrière-plans 🎭", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Choisissez un effet visuel ou fond virtuel :", fontSize = 12.sp)
                        listOf("Lumière céleste ✝️", "Fond Temple & Autel 🏛️", "Filtre Douceur 🌸", "Aura Dorée ✨").forEach { eff ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showEffectsDialog = false
                                        moderationToastMessage = "Effet '$eff' sélectionné"
                                    }
                            ) {
                                Text(eff, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showEffectsDialog = false }) { Text("Fermer") }
                }
            )
        }

        if (showSettingsDialog) {
            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                title = { Text("Paramètres du Live Direct", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Autoriser les commentaires")
                            Checkbox(checked = true, onCheckedChange = {})
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Mode Abonnés uniquement")
                            Checkbox(checked = false, onCheckedChange = {})
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Filtre anti-spam auto")
                            Checkbox(checked = true, onCheckedChange = {})
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showSettingsDialog = false; moderationToastMessage = "Paramètres du Live mis à jour" }) { Text("Enregistrer") }
                }
            )
        }

        if (showPollDialog) {
            AlertDialog(
                onDismissRequest = { showPollDialog = false },
                title = { Text("Sondage en Direct 📊", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Posez une question en temps réel aux spectateurs :", fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pollQuestionText,
                            onValueChange = { pollQuestionText = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { showPollDialog = false; moderationToastMessage = "Sondage lancé !" }) { Text("Lancer le sondage") }
                }
            )
        }

        if (showPromoteDialog) {
            AlertDialog(
                onDismissRequest = { showPromoteDialog = false },
                title = { Text("Promouvoir le Live 🚀", fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text("Augmentez la visibilité de votre direct auprès des fidèles et passionnés.", fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("• Envoi de notification push aux abonnés", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        Text("• Mettre en avant dans la page Explorer", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                },
                confirmButton = {
                    Button(onClick = { showPromoteDialog = false; moderationToastMessage = "Promotion du live activée !" }) { Text("Activer la promotion") }
                }
            )
        }
    }
}

@Composable
fun LiveChatMessageRow(
    data: LiveChatMessageData,
    isBanned: Boolean = false,
    onMessageClick: () -> Unit = {}
) {
    if (data.isSystemMessage) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFFE63946).copy(alpha = 0.2f),
            border = BorderStroke(1.dp, Color(0xFFE63946).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFE63946), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(data.text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onMessageClick() }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(if (isBanned) Color.Gray else data.avatarColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(data.author.take(1), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (data.isDeleted) Color.Black.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.55f),
            border = BorderStroke(
                width = 0.5.dp,
                color = when {
                    data.isDeleted -> Color.Gray.copy(alpha = 0.3f)
                    isBanned -> Color.Red.copy(alpha = 0.5f)
                    data.badge == UserBadge.HOST -> Color(0xFFE63946)
                    data.badge == UserBadge.VIP -> Color(0xFFFFB703)
                    data.badge == UserBadge.MODERATOR -> Color(0xFF457B9D)
                    else -> Color.White.copy(alpha = 0.15f)
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(data.author, fontWeight = FontWeight.Bold, color = if (isBanned) Color.Gray else Color(0xFFFFB703), fontSize = 11.sp)
                
                if (isBanned) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(shape = CircleShape, color = Color.Red.copy(alpha = 0.8f)) {
                        Text("Banni 🚫", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                } else {
                    when (data.badge) {
                        UserBadge.HOST -> {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(shape = CircleShape, color = Color(0xFFE63946)) {
                                Text("Hôte 👑", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                        UserBadge.VIP -> {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(shape = CircleShape, color = Color(0xFFFFB703)) {
                                Text("VIP ⭐", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                        UserBadge.MODERATOR -> {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(shape = CircleShape, color = Color(0xFF457B9D)) {
                                Text("Mod 🛡️", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                        else -> {}
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                if (data.isDeleted) {
                    Text("🚫 Message supprimé par la modération", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.Light)
                } else {
                    Text(data.text, color = Color.White, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun SetupFeatureItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier.size(50.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

