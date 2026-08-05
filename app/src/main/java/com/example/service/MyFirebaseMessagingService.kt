package com.example.service

import android.util.Log
import com.example.data.messaging.FcmNotificationManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM Token: $token")
        // Token update logic or server sync
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        Log.d(TAG, "From: ${remoteMessage.from}")

        // Check data payload
        val data = remoteMessage.data
        val type = data["type"] ?: remoteMessage.notification?.title?.let {
            if (it.contains("direct", ignoreCase = true) || it.contains("live", ignoreCase = true)) "live_start" else "new_video"
        } ?: "new_video"

        val creatorName = data["creator_name"] ?: data["creator"] ?: "Créateur suivi"
        val targetId = data["target_id"] ?: data["video_id"]

        val title = remoteMessage.notification?.title
            ?: data["title"]
            ?: if (type == "live_start") "🔴 Direct démarré !" else "📹 Nouvelle vidéo disponible !"

        val body = remoteMessage.notification?.body
            ?: data["body"]
            ?: "$creatorName vient d'accueillir sa communauté en direct."

        Log.d(TAG, "FCM Notification Received: type=$type, title=$title, creator=$creatorName")

        // Trigger Android System Notification
        FcmNotificationManager.getInstance(applicationContext).showSystemNotification(
            type = type,
            title = title,
            body = body,
            creatorName = creatorName,
            targetId = targetId
        )
    }

    companion object {
        private const val TAG = "MyFirebaseMessagingService"
    }
}
