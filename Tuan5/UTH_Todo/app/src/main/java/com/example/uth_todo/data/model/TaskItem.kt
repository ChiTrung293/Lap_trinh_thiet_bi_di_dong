package com.example.uth_todo.data.model

import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.PropertyName

@IgnoreExtraProperties
data class TaskItem(
    var id: String = "",
    var title: String = "",
    var category: String = "Học tập", // "Học tập" hoặc "Cuộc sống"
    var time: String = "09:00",
    @get:PropertyName("isCompleted")
    @set:PropertyName("isCompleted")
    var isCompleted: Boolean = false,
    var attachmentUrl: String? = null,
    var createdAt: Long = System.currentTimeMillis(),
    var userId: String = ""
)
