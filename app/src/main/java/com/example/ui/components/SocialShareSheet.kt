package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Video

/**
 * Fonction utilitaire centrale pour diffuser du contenu spirituel via les applications installées.
 */
fun shareVideoToApps(context: Context, video: Video) {
    val shareText = buildString {
        append("🕊️ *Sentiers Spirituels*\n")
        append("Découvrez l'enseignement : « ${video.title} » par ${video.author.ifBlank { "Guide Spirituel" }}\n")
        if (video.traditionId.isNotBlank() && video.traditionId != "general") {
            append("Tradition : ${video.traditionId.uppercase()}\n")
        }
        append("\nRegarder sur Sentiers : https://sentiers-app.com/video/${video.id}")
    }

    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_SUBJECT, video.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }

    val chooserIntent = Intent.createChooser(sendIntent, "Diffuser « ${video.title} » via")
    chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooserIntent)
}

/**
 * Fonction pour copier le lien spirituel dans le presse-papiers.
 */
fun copyVideoLinkToClipboard(context: Context, video: Video) {
    val shareText = "« ${video.title} » par ${video.author} - https://sentiers-app.com/video/${video.id}"
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Lien vidéo spirituelle Sentiers", shareText)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Lien copié dans le presse-papiers 📋", Toast.LENGTH_SHORT).show()
}

data class SharePlatform(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val packageName: String? = null
)

/**
 * Feuillets de partage social élégant (ModalBottomSheet) pour chaque vidéo dans le feed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialShareSheet(
    video: Video,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val sharePlatforms = listOf(
        SharePlatform(
            id = "system",
            name = "Toutes les apps",
            icon = Icons.Outlined.Share,
            color = Color(0xFFD4A24C)
        ),
        SharePlatform(
            id = "copy",
            name = "Copier le lien",
            icon = Icons.Outlined.ContentCopy,
            color = Color(0xFF3B82F6)
        ),
        SharePlatform(
            id = "whatsapp",
            name = "WhatsApp",
            icon = Icons.Default.Chat,
            color = Color(0xFF25D366),
            packageName = "com.whatsapp"
        ),
        SharePlatform(
            id = "telegram",
            name = "Telegram",
            icon = Icons.Default.Send,
            color = Color(0xFF0088CC),
            packageName = "org.telegram.messenger"
        ),
        SharePlatform(
            id = "sms",
            name = "Message SMS",
            icon = Icons.Outlined.Message,
            color = Color(0xFF10B981)
        )
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF161821),
        scrimColor = Color.Black.copy(alpha = 0.6f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier.testTag("social_share_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Poignée et En-tête
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD4A24C).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            tint = Color(0xFFD4A24C),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Partager le contenu spirituel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF3F4F6)
                        )
                        Text(
                            text = "Diffuser la paix et la sagesse",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fermer",
                        tint = Color(0xFF9CA3AF)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Prévisualisation de la vidéo à partager
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1E212E),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2E3346))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(Color(0xFF242838), Color(0xFF383E58))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFFD4A24C),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Par ${video.author.ifBlank { "Sentiers Spirituels" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Grille des options de partage
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(sharePlatforms) { platform ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                when (platform.id) {
                                    "system" -> {
                                        shareVideoToApps(context, video)
                                    }
                                    "copy" -> {
                                        copyVideoLinkToClipboard(context, video)
                                    }
                                    "sms" -> {
                                        val smsIntent = Intent(Intent.ACTION_VIEW).apply {
                                            data = Uri.parse("sms:")
                                            putExtra("sms_body", "Regardez cette vidéo spirituelle : ${video.title} - https://sentiers-app.com/video/${video.id}")
                                        }
                                        try {
                                            context.startActivity(smsIntent)
                                        } catch (e: Exception) {
                                            shareVideoToApps(context, video)
                                        }
                                    }
                                    else -> {
                                        if (platform.packageName != null) {
                                            val targetIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, "🕊️ « ${video.title} » par ${video.author}\nhttps://sentiers-app.com/video/${video.id}")
                                                type = "text/plain"
                                                `package` = platform.packageName
                                            }
                                            try {
                                                context.startActivity(targetIntent)
                                            } catch (e: Exception) {
                                                // Fallback vers le sélecteur général si l'app n'est pas installée
                                                shareVideoToApps(context, video)
                                            }
                                        } else {
                                            shareVideoToApps(context, video)
                                        }
                                    }
                                }
                                onDismiss()
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(platform.color.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = platform.icon,
                                contentDescription = platform.name,
                                tint = platform.color,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = platform.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = Color(0xFFE5E7EB),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
