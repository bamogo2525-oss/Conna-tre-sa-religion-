package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onTraditionClick: (String) -> Unit,
    onVideoClick: (String) -> Unit,
    onAIGuideClick: () -> Unit,
    onNavigateToDialogue: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            SentiersHeader()
        },
        containerColor = Color(0xFF0F111A)
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            ContinueWatchingCard()
            
            MainVideoFeedScreen(
                viewModel = viewModel,
                onVideoClick = onVideoClick,
                onAIGuideClick = onAIGuideClick,
                onNavigateToStudio = {},
                onNavigateToDialogue = onNavigateToDialogue
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SentiersHeader() {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Explore, contentDescription = null, tint = Color(0xFFD4A24C), modifier = Modifier.size(24.dp))
                Text("Sentiers", fontWeight = FontWeight.Bold, color = Color(0xFFF3F4F6), fontSize = 20.sp)
            }
        },
        actions = {
            IconButton(onClick = { /* Search */ }) {
                Icon(Icons.Default.Search, contentDescription = "Rechercher", tint = Color(0xFFE5E7EB))
            }
            IconButton(onClick = { /* Notifications */ }) {
                Box {
                    Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Color(0xFFE5E7EB))
                    // Badge would go here
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F111A).copy(alpha = 0.9f))
    )
}

@Composable
fun ContinueWatchingCard() {
    Surface(
        modifier = Modifier.padding(16.dp),
        color = Color(0xFF161821),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Placeholder for thumbnail
            Surface(modifier = Modifier.size(80.dp, 45.dp), color = Color(0xFF242838), shape = RoundedCornerShape(8.dp)) {}
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Titre de la vidéo en cours", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Auteur", color = Color(0xFF9CA3AF), fontSize = 12.sp)
                // Progress bar placeholder
                Box(modifier = Modifier.fillMaxWidth().height(4.dp).padding(top = 2.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(0.6f).height(4.dp).background(Color(0xFFD4A24C)))
                }
            }
        }
    }
}
