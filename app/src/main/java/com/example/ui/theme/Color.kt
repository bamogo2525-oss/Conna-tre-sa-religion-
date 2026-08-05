package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Sentiers 2026 Redesign Tokens - Luxurious Midnight & Gold
val SurfacePrimary = Color(0xFF0A0C14) // Deeper Midnight
val SurfaceSecondary = Color(0xFF121420)
val SurfaceTertiary = Color(0xFF1A1D2D)
val SurfaceHover = Color(0xFF222638)

val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFF9CA3AF)
val TextTertiary = Color(0xFF6B7280)
val TextHeadings = Color(0xFFFFFFFF)

val AccentGold = Color(0xFFEAB308) // More vibrant gold
val AccentGoldHover = Color(0xFFFACC15)
val AccentGoldActive = Color(0xFFCA8A04)
val LinkBlue = Color(0xFFA8C5E8)

// Tradition Colors (Optimized for contrast and luxury feel)
val ChristianGold = Color(0xFFFFD700)
val IslamTeal = Color(0xFF2DD4BF)
val JudaismTerracotta = Color(0xFFF87171)
val BuddhismLavender = Color(0xFFC084FC)
val HinduismRose = Color(0xFFF472B6)
val FreeSpiritSage = Color(0xFF4ADE80)

// Semantic Colors
val SuccessGreen = Color(0xFF81C784)
val ErrorRed = Color(0xFFE57373)
val WarningOrange = Color(0xFFFFB74D)
val InfoBlue = Color(0xFF64B5F6)

val DarkColorScheme = darkColorScheme(
    primary = AccentGold,
    onPrimary = SurfacePrimary,
    primaryContainer = Color(0xFF3E2F1A),
    onPrimaryContainer = TextPrimary,
    secondary = TextPrimary,
    onSecondary = SurfacePrimary,
    tertiary = IslamTeal,
    background = SurfacePrimary,
    onBackground = TextPrimary,
    surface = SurfaceSecondary,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceTertiary,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF2F3244),
    error = ErrorRed
)

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF8C6212),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFDF4E5),
    onPrimaryContainer = Color(0xFF3E2F1A),
    secondary = SurfacePrimary,
    onSecondary = Color.White,
    tertiary = IslamTeal,
    background = Color(0xFFF9F9FB),
    onBackground = SurfacePrimary,
    surface = Color.White,
    onSurface = SurfacePrimary,
    surfaceVariant = Color(0xFFF0F0F5),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF79747E),
    error = ErrorRed
)

