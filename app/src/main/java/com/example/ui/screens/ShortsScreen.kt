package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.ui.MainViewModel
import com.example.ui.components.VerticalSpiritualVideoFeed

@Composable
fun ShortsScreen(
    viewModel: MainViewModel, 
    onNavigateToLive: () -> Unit,
    onNavigateToCapture: () -> Unit
) {
    val shorts by viewModel.shorts.collectAsState()

    VerticalSpiritualVideoFeed(
        videos = shorts,
        modifier = Modifier.fillMaxSize(),
        viewModel = viewModel,
        onNavigateToLive = onNavigateToLive,
        onNavigateToCapture = onNavigateToCapture
    )
}

