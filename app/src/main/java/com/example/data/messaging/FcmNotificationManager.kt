package com.example.data.messaging

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CreatorSubscription(
    val creatorId: String,
    val creatorName: String,
    val creatorAvatarUrl: String? = null,
    val notifyLive: Boolean = true,
    val notifyVideo: Boolean = true
)

data class FcmNotificationItem(
    val id: String,
    val type: String, // "live_start" or "new_video"
    val creatorName: String,
    val title: String,
    val body: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val targetId: String? = null
)

class FcmNotificationManager private constructor(private val context: Context) {

    private val _subscriptions = MutableStateFlow<List<CreatorSubscription>>(
        listOf(
            CreatorSubscription("u1", "Pasteur Marc", notifyLive = true, notifyVideo = true),
            CreatorSubscription("u2", "Imam Ahmed", notifyLive = true, notifyVideo = true),
            CreatorSubscription("u3", "Sœur Marie", notifyLive = true, notifyVideo = false),
            CreatorSubscription("u4", "Rabbin David", notifyLive = false, notifyVideo = true)
        )
    )
    val subscriptions: StateFlow<List<CreatorSubscription>> = _subscriptions.asStateFlow()

    private val _notificationsHistory = MutableStateFlow<List<FcmNotificationItem>>(
        listOf(
            FcmNotificationItem(
                id = "n1",
                type = "live_start",
                creatorName = "Pasteur Marc",
                title = "🎙️ Pasteur Marc est en direct !",
                body = "Rejoignez le culte en direct : 'La Puissance de la Prière et la Foi'.",
                timestampMs = System.currentTimeMillis() - 900000,
                targetId = "live"
            ),
            FcmNotificationItem(
                id = "n2",
                type = "new_video",
                creatorName = "Imam Ahmed",
                title = "📹 Nouvelle vidéo de Imam Ahmed",
                body = "Regardez : 'La Sagesse et la Paix dans le Soufisme'.",
                timestampMs = System.currentTimeMillis() - 7200000,
                targetId = "v2"
            )
        )
    )
    val notificationsHistory: StateFlow<List<FcmNotificationItem>> = _notificationsHistory.asStateFlow()

    private val _fcmToken = MutableStateFlow<String?>(null)
    val fcmToken: StateFlow<String?> = _fcmToken.asStateFlow()

    init {
        createNotificationChannels()
        fetchFcmToken()
    }

    private fun fetchFcmToken() {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                try {
                    if (task.isSuccessful) {
                        val token = task.result
                        _fcmToken.value = token
                        Log.d(TAG, "FCM Token retrieved: $token")
                    } else {
                        Log.w(TAG, "Fetching FCM registration token skipped or failed (offline/mock fallback mode)", task.exception)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "FCM Token task completion error caught gracefully", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "FCM non disponible ou Google Play Services indisponibles (mode local actif)", e)
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val liveChannel = NotificationChannel(
                CHANNEL_ID_LIVE,
                "Alertes Directs Créateurs 🔴",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications envoyées lorsqu'un créateur suivi commence un direct (Live stream)."
                enableVibration(true)
            }

            val videoChannel = NotificationChannel(
                CHANNEL_ID_VIDEO,
                "Nouvelles Vidéos Créateurs 📹",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications envoyées lorsqu'un créateur suivi publie une nouvelle vidéo."
            }

            notificationManager.createNotificationChannel(liveChannel)
            notificationManager.createNotificationChannel(videoChannel)
        }
    }

    fun isFollowingCreator(creatorId: String): Boolean {
        return _subscriptions.value.any { it.creatorId == creatorId }
    }

    fun toggleFollowCreator(creatorId: String, creatorName: String) {
        val currentList = _subscriptions.value.toMutableList()
        val existingIndex = currentList.indexOfFirst { it.creatorId == creatorId }

        if (existingIndex != -1) {
            // Unfollow
            val sub = currentList[existingIndex]
            currentList.removeAt(existingIndex)
            unsubscribeFromTopics(sub.creatorId)
        } else {
            // Follow
            val newSub = CreatorSubscription(creatorId, creatorName, notifyLive = true, notifyVideo = true)
            currentList.add(newSub)
            subscribeToTopics(creatorId, notifyLive = true, notifyVideo = true)
        }
        _subscriptions.value = currentList
    }

    fun updateNotificationPreference(creatorId: String, notifyLive: Boolean, notifyVideo: Boolean) {
        _subscriptions.value = _subscriptions.value.map { sub ->
            if (sub.creatorId == creatorId) {
                if (notifyLive != sub.notifyLive) {
                    if (notifyLive) subscribeTopic("creator_${cleanTopicId(creatorId)}_live")
                    else unsubscribeTopic("creator_${cleanTopicId(creatorId)}_live")
                }
                if (notifyVideo != sub.notifyVideo) {
                    if (notifyVideo) subscribeTopic("creator_${cleanTopicId(creatorId)}_video")
                    else unsubscribeTopic("creator_${cleanTopicId(creatorId)}_video")
                }
                sub.copy(notifyLive = notifyLive, notifyVideo = notifyVideo)
            } else {
                sub
            }
        }
    }

    private fun subscribeToTopics(creatorId: String, notifyLive: Boolean, notifyVideo: Boolean) {
        val cleanId = cleanTopicId(creatorId)
        if (notifyLive) subscribeTopic("creator_${cleanId}_live")
        if (notifyVideo) subscribeTopic("creator_${cleanId}_video")
    }

    private fun unsubscribeFromTopics(creatorId: String) {
        val cleanId = cleanTopicId(creatorId)
        unsubscribeTopic("creator_${cleanId}_live")
        unsubscribeTopic("creator_${cleanId}_video")
    }

    private fun cleanTopicId(id: String): String {
        return id.replace("[^a-zA-Z0-9-_.~%]".toRegex(), "_")
    }

    private fun subscribeTopic(topic: String) {
        try {
            FirebaseMessaging.getInstance().subscribeToTopic(topic)
                .addOnCompleteListener { task ->
                    try {
                        if (task.isSuccessful) {
                            Log.d(TAG, "Subscribed to FCM topic: $topic")
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Topic subscription error caught", e)
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error subscribing to topic $topic (mode local actif)", e)
        }
    }

    private fun unsubscribeTopic(topic: String) {
        try {
            FirebaseMessaging.getInstance().unsubscribeFromTopic(topic)
                .addOnCompleteListener { task ->
                    try {
                        if (task.isSuccessful) {
                            Log.d(TAG, "Unsubscribed from FCM topic: $topic")
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Topic unsubscription error caught", e)
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error unsubscribing from topic $topic (mode local actif)", e)
        }
    }

    fun showSystemNotification(
        type: String,
        title: String,
        body: String,
        creatorName: String,
        targetId: String? = null
    ) {
        val channelId = if (type == "live_start") CHANNEL_ID_LIVE else CHANNEL_ID_VIDEO
        val notificationId = System.currentTimeMillis().toInt()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("NOTIFICATION_TYPE", type)
            putExtra("TARGET_ID", targetId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (type == "live_start") NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            notificationManager.notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission missing for notification post", e)
        }

        // Add to history state
        val newItem = FcmNotificationItem(
            id = notificationId.toString(),
            type = type,
            creatorName = creatorName,
            title = title,
            body = body,
            timestampMs = System.currentTimeMillis(),
            targetId = targetId
        )
        _notificationsHistory.value = listOf(newItem) + _notificationsHistory.value
    }

    fun simulateCreatorLiveStart(creatorName: String, liveTitle: String) {
        showSystemNotification(
            type = "live_start",
            title = "🔴 DIRECT : $creatorName a démarré un live !",
            body = "« $liveTitle » — Rejoignez la communauté en direct dès maintenant.",
            creatorName = creatorName,
            targetId = "live"
        )
    }

    fun simulateCreatorNewVideo(creatorName: String, videoTitle: String) {
        showSystemNotification(
            type = "new_video",
            title = "📹 NOUVELLE VIDÉO de $creatorName",
            body = "« $videoTitle » est disponible. Cliquez pour visionner la vidéo.",
            creatorName = creatorName,
            targetId = "video_demo"
        )
    }

    fun markAllNotificationsRead() {
        _notificationsHistory.value = _notificationsHistory.value.map { it.copy(isRead = true) }
    }

    companion object {
        const val TAG = "FcmNotificationManager"
        const val CHANNEL_ID_LIVE = "fcm_channel_live_events"
        const val CHANNEL_ID_VIDEO = "fcm_channel_new_videos"

        @Volatile
        private var INSTANCE: FcmNotificationManager? = null

        fun getInstance(context: Context): FcmNotificationManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FcmNotificationManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
