package com.example.ui.messaging

import androidx.compose.animation.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.messaging.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MessageBubble(
    message: Message,
    isMe: Boolean,
    onReaction: (String) -> Unit
) {
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val unreadGold = Color(0xFFD4A24C) // Gold accent
    val creatorBubbleBg = Color(0xFF2F8B7C) // Spiritual teal
    val memberBubbleBg = Color(0xFF1F1F2B)  // Darker slate for members
    val textColor = Color.White

    val senderName = remember(message.senderId) {
        when (message.senderId) {
            "me" -> "Moi"
            "user_1" -> "Marie Claire"
            "user_2" -> "Jean-Baptiste"
            "user_3" -> "Marc Antoine"
            else -> "Membre"
        }
    }

    val senderRole = remember(message.senderId) {
        when {
            isMe -> "Guide Sentiers"
            message.senderId == "user_1" -> "Abonné"
            message.senderId == "user_2" -> "Bénévole"
            message.senderId == "user_3" -> "Modérateur"
            else -> "Membre"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 16.dp),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        if (!isMe) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
            ) {
                Text(
                    text = senderName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = unreadGold.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = unreadGold.copy(alpha = 0.1f),
                    border = BorderStroke(0.5.dp, unreadGold.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = senderRole,
                        color = unreadGold,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        Surface(
            color = if (isMe) Color.Transparent else memberBubbleBg,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMe) 20.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 20.dp
            ),
            modifier = if (isMe) {
                Modifier.background(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(creatorBubbleBg, creatorBubbleBg.copy(alpha = 0.8f))
                    ),
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 4.dp
                    )
                )
            } else Modifier,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = timeFormat.format(Date(message.timestamp)),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 10.sp
                    )
                    if (isMe) {
                        MessageStatusIcon(status = message.status, color = Color.White.copy(alpha = 0.5f))
                    }
                }
            }
        }
        
        if (message.reactions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .offset(x = if (isMe) (-4).dp else 4.dp)
            ) {
                message.reactions.split(",").forEach { reaction ->
                    Surface(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .clickable { onReaction(reaction) },
                        color = Color(0xFF1A1A28),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Text(
                            text = reaction,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MessageStatusIcon(status: MessageStatus, color: Color) {
    val unreadGreen = Color(0xFFD4A24C) // Gold accent
    val readBlue = Color(0xFF2F8B7C) // Beautiful spiritual teal read check

    val icon = when (status) {
        MessageStatus.SENDING -> Icons.Default.AccessTime
        MessageStatus.SENT -> Icons.Default.Check
        MessageStatus.RECEIVED -> Icons.Default.DoneAll
        MessageStatus.READ -> Icons.Default.DoneAll
    }
    val tint = when (status) {
        MessageStatus.READ -> readBlue
        MessageStatus.RECEIVED -> color
        MessageStatus.SENT -> color
        MessageStatus.SENDING -> color.copy(alpha = 0.5f)
    }
    
    Icon(
        imageVector = icon,
        contentDescription = "Statut de lecture",
        modifier = Modifier.size(15.dp),
        tint = tint
    )
}

@Composable
fun ConversationItem(
    conversation: Conversation,
    onClick: () -> Unit
) {
    val now = System.currentTimeMillis()
    val isToday = (now - conversation.lastMessageTime) < 86400000L
    val timeFormat = remember(isToday) {
        if (isToday) SimpleDateFormat("HH:mm", Locale.getDefault())
        else SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    }

    val unreadColor = Color(0xFFD4A24C) // Vibrant spiritual gold accent
    val mentionBgColor = Color(0xFF2C2518) // Dark gold/bronze mention background

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar with group badge
        Box(modifier = Modifier.size(52.dp)) {
            val bgColors = listOf(
                Color(0xFF4A3E3D), Color(0xFF3E4A3D), Color(0xFF3D424A),
                Color(0xFF4A3D48), Color(0xFF524430), Color(0xFF324D43)
            )
            val avatarColor = bgColors[Math.abs(conversation.name.hashCode()) % bgColors.size]

            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = avatarColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (conversation.isGroup) {
                        Icon(
                            Icons.Default.Groups,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Text(
                            text = conversation.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (conversation.isGroup) {
                Surface(
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.BottomEnd),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Text Info Column
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conversation.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = timeFormat.format(Date(conversation.lastMessageTime)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (conversation.unreadCount > 0) unreadColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Snippet line
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!conversation.lastSenderName.isNullOrEmpty()) {
                        Text(
                            text = "${conversation.lastSenderName} : ",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }

                    // Media Type Icon
                    when (conversation.lastMessageType) {
                        MessageType.IMAGE -> {
                            Icon(
                                Icons.Default.Image,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp).padding(end = 4.dp),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        MessageType.AUDIO -> {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp).padding(end = 4.dp),
                                tint = unreadColor
                            )
                        }
                        MessageType.VIDEO -> {
                            Icon(
                                Icons.Default.Videocam,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp).padding(end = 4.dp),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        else -> {}
                    }

                    Text(
                        text = conversation.lastMessageText ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Badges Column
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    if (conversation.mentionCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = mentionBgColor,
                            border = BorderStroke(1.dp, unreadColor.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "@",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = unreadColor
                                )
                                Text(
                                    text = "${conversation.mentionCount}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = unreadColor,
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                            }
                        }
                    }

                    if (conversation.unreadCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = unreadColor
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = conversation.unreadCount.toString(),
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (conversation.isPinned) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "Épinglé",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}
