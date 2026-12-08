package com.example.uth_todo.data.model

import com.google.firebase.database.IgnoreExtraProperties

enum class NotificationType {
    UPCOMING, // Sắp đến hạn
    OVERDUE,  // Đã quá hạn
    SUCCESS,  // Làm tốt lắm!
    REMINDER  // Nhắc việc
}

@IgnoreExtraProperties
data class NotificationItem(
    var id: String = "",
    var title: String = "",
    var body: String = "",
    var timeLabel: String = "",
    var type: String = NotificationType.REMINDER.name,
    var isRead: Boolean = false,
    var timestamp: Long = System.currentTimeMillis()
) {
    fun resolveType(): NotificationType {
        return try {
            NotificationType.valueOf(type)
        } catch (_: Exception) {
            NotificationType.REMINDER
        }
    }
}
