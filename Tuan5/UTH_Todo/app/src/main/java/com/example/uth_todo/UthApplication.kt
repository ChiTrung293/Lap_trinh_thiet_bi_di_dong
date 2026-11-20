package com.example.uth_todo

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

class UthApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Khởi tạo Firebase
        try {
            FirebaseApp.initializeApp(this)
        } catch (_: Exception) {}

        // Kích hoạt Offline Persistence cho Realtime Database
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true)
        } catch (_: Exception) {}

        // Tạo Notification Channel cho FCM
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "UTH SmartTasks Notifications"
            val descriptionText = "Thông báo nhiệm vụ và cập nhật từ UTH SmartTasks"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel("uth_smarttasks_notifications", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
