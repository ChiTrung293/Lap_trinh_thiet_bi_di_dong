package com.example.uth_todo.data.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.uth_todo.MainActivity
import com.example.uth_todo.R
import com.example.uth_todo.data.model.NotificationItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class UthFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        saveTokenToDatabase(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "UTH SmartTasks"
        val message = remoteMessage.notification?.body ?: remoteMessage.data["message"] ?: "Bạn có thông báo mới!"

        showNotification(title, message)
        saveNotificationToDatabase(title, message)
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "uth_smarttasks_notifications"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "UTH Tasks Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun saveTokenToDatabase(token: String) {
        try {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null) {
                FirebaseDatabase.getInstance().getReference("users")
                    .child(user.uid)
                    .child("fcmToken")
                    .setValue(token)
            }
        } catch (_: Exception) {}
    }

    private fun saveNotificationToDatabase(title: String, message: String) {
        try {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null) {
                val notifRef = FirebaseDatabase.getInstance().getReference("users")
                    .child(user.uid)
                    .child("notifications")
                    .push()
                val id = notifRef.key ?: System.currentTimeMillis().toString()
                val item = NotificationItem(
                    id = id,
                    title = title,
                    body = message,
                    timestamp = System.currentTimeMillis()
                )
                notifRef.setValue(item)
            }
        } catch (_: Exception) {}
    }
}
