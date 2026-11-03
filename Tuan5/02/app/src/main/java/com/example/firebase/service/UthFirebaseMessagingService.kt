package com.example.firebase.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.firebase.MainActivity
import com.example.firebase.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class UthFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM Token: $token")
        saveTokenToDatabase(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "UTH SmartTasks"
        val body = remoteMessage.notification?.body ?: remoteMessage.data["message"] ?: "Bạn có thông báo mới!"

        showNotification(title, body)
        saveNotificationToDatabase(title, body)
    }

    private fun showNotification(title: String, body: String) {
        val channelId = "uth_smart_tasks_channel"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Thông báo UTH SmartTasks",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Kênh thông báo tác vụ và hệ thống"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        notificationManager.notify(System.currentTimeMillis().toInt(), notificationBuilder.build())
    }

    private fun saveTokenToDatabase(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        try {
            FirebaseDatabase.getInstance().getReference("users")
                .child(uid)
                .child("fcmToken")
                .setValue(token)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save FCM token to database", e)
        }
    }

    private fun saveNotificationToDatabase(title: String, body: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        try {
            val notifRef = FirebaseDatabase.getInstance().getReference("users")
                .child(uid)
                .child("notifications")
                .push()

            val notifItem = mapOf(
                "id" to notifRef.key,
                "title" to title,
                "body" to body,
                "timestamp" to System.currentTimeMillis()
            )
            notifRef.setValue(notifItem)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save notification to database", e)
        }
    }

    companion object {
        private const val TAG = "UthFCMService"
    }
}
