package com.example.uth_todo.data.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class NotificationItem(
    var id: String = "",
    var title: String = "",
    var body: String = "",
    var timestamp: Long = System.currentTimeMillis()
)
