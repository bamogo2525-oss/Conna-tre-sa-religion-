package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Palette de couleurs de fond pour la carte de texte
 */
data class TextCardColorOption(
    val id: String,
    val name: String,
    val cardBg: Color,
    val textColor: Color,
    val accentLineColor: Color
)

val cardColorOptions = listOf(
    TextCardColorOption("white", "Pur Blanc", Color(0xFFFFFFFF), Color(0xFF1F2937), Color(0xFFE11D48)),
    TextCardColorOption("cream", "Crème Douce", Color(0xFFFAF7F0), Color(0xFF292524), Color(0xFFD4A24C)),
    TextCardColorOption("pink", "Rose Pastel", Color(0xFFFFF0F3), Color(0xFF831843), Color(0xFFF43F5E)),
    TextCardColorOption("sky", "Ciel Serein", Color(0xFFF0F9FF), Color(0xFF0C4A6E), Color(0xFF0284C7)),
    TextCardColorOption("sage", "Sauge Zen", Color(0xFFF0FDF4), Color(0xFF14532D), Color(0xFF16A34A)),
    TextCardColorOption("dark", "Nuit Étoilée", Color(0xFF18181B), Color(0xFFF4F4F5), Color(0xFFD4A24C))
)

/**
 * Écran d'édition permettant de "CRÉER UNE IMAGE DE TON TEXTE"
 * Reproduction exacte du style présenté dans l'image avec fond quadrillé à points,
 * éléments décoratifs en arrière-plan et grande carte centrale personnalisable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTextImageScreen(
    onBackClick: () -> Unit,
    onNextClick: (text: String, colorOptionId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var textValue by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(cardColorOptions[0]) }
    var textAlign by remember { mutableStateOf(TextAlign.Left) }
    var showColorPalette by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .testTag("create_text_image_screen")
    ) {
        // 1. Fond quadrillé à points décoratifs (Dot Grid Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSpacing = 24.dp.toPx()
            val dotRadius = 1.5.dp.toPx()
            val width = size.width
            val height = size.height

            var x = 0f
            while (x < width) {
                var y = 0f
                while (y < height) {
                    drawCircle(
                        color = Color(0xFFD1D5DB).copy(alpha = 0.45f),
                        radius = dotRadius,
                        center = Offset(x, y)
                    )
                    y += gridSpacing
                }
                x += gridSpacing
            }
        }

        // 2. Éléments de cartes décoratives flottantes en arrière-plan (arrière-plan artistique)
        DecorativeBackgroundCards()

        // 3. Contenu principal (En-tête, Carte d'édition centrale, Options & Bouton)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // En-tête : Fleche de retour + Titre
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "CRÉE UNE IMAGE DE TON TEXTE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = Color(0xFF111827),
                    fontSize = 17.sp
                )
            }

            Spacer(modifier = Modifier.weight(0.1f))

            // Carte d'édition centrale (La grande carte blanche / personnalisable)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = Color.Black.copy(alpha = 0.08f)
                    )
                    .clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = selectedColor.cardBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Ligne accentuée sur le côté gauche (Curseur/Accroche visuelle)
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(32.dp)
                                .background(selectedColor.accentLineColor, RoundedCornerShape(2.dp))
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        // Champ de texte interactif
                        BasicTextField(
                            value = textValue,
                            onValueChange = { textValue = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .testTag("text_input_field"),
                            textStyle = TextStyle(
                                color = selectedColor.textColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 30.sp,
                                textAlign = textAlign,
                                fontFamily = FontFamily.Default
                            ),
                            cursorBrush = SolidColor(selectedColor.accentLineColor),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (textValue.isEmpty()) {
                                        Text(
                                            text = "Partage tes pensées ou tes questions pour lancer des conversations",
                                            color = selectedColor.textColor.copy(alpha = 0.45f),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Normal,
                                            lineHeight = 30.sp,
                                            textAlign = textAlign
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Barre d'outils de personnalisation (Couleurs et Alignement)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Boutons d'alignement du texte
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(Color.White, CircleShape)
                        .padding(4.dp)
                ) {
                    IconButton(
                        onClick = { textAlign = TextAlign.Left },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatAlignLeft,
                            contentDescription = "Aligner à gauche",
                            tint = if (textAlign == TextAlign.Left) Color(0xFFE11D48) else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { textAlign = TextAlign.Center },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatAlignCenter,
                            contentDescription = "Centrer",
                            tint = if (textAlign == TextAlign.Center) Color(0xFFE11D48) else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { textAlign = TextAlign.Right },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatAlignRight,
                            contentDescription = "Aligner à droite",
                            tint = if (textAlign == TextAlign.Right) Color(0xFFE11D48) else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Palette de couleurs de fond
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cardColorOptions.take(5).forEach { option ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(option.cardBg)
                                .border(
                                    width = if (selectedColor.id == option.id) 2.dp else 1.dp,
                                    color = if (selectedColor.id == option.id) Color(0xFFE11D48) else Color(0xFFE5E7EB),
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = option },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColor.id == option.id) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = option.accentLineColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.1f))

            // Bouton principal d'action "Suivant" (Style arrondi rose pastel / vivant)
            Button(
                onClick = {
                    onNextClick(
                        textValue.ifBlank { "Partage tes pensées ou tes questions pour lancer des conversations" },
                        selectedColor.id
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(bottom = 8.dp)
                    .testTag("next_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF88D9E),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(
                    text = "Suivant",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Cartes et fragments décoratifs flottants en arrière-plan pour reproduire
 * le fond artistique de la photo (notes manuscrites, bulles, questions).
 */
@Composable
private fun DecorativeBackgroundCards() {
    Box(modifier = Modifier.fillMaxSize()) {
        // Note supérieure droite (Thailandaise/Manuscrite)
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 90.dp, end = 4.dp)
                .width(90.dp)
                .height(140.dp)
                .rotate(8f),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFFF7ED).copy(alpha = 0.85f),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = "คือเวลา...",
                    fontSize = 12.sp,
                    color = Color(0xFF4B5563),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "วิ่งใน...",
                    fontSize = 11.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }

        // Note inférieure droite ("Where can I find a nice cup of coffee?")
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 120.dp, end = 10.dp)
                .width(180.dp)
                .height(120.dp)
                .rotate(-5f),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFF0FDF4).copy(alpha = 0.9f),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Where can I find a nice cup of coffee?",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Note gauche (Fragment café)
        Surface(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(top = 80.dp)
                .offset(x = (-30).dp)
                .width(100.dp)
                .height(130.dp)
                .rotate(-10f),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFFFFFF).copy(alpha = 0.85f),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "café ☕",
                    fontSize = 12.sp,
                    color = Color(0xFF374151)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "en la...",
                    fontSize = 11.sp,
                    color = Color(0xFF9CA3AF)
                )
            }
        }
    }
}
