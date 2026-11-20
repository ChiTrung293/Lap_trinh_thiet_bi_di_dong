package com.example.uth_todo.data.firebase

import com.example.uth_todo.data.model.TaskItem
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirebaseTaskRepository {

    private val db: FirebaseDatabase? get() = try { FirebaseDatabase.getInstance() } catch (e: Exception) { null }
    private val firestore: FirebaseFirestore? get() = try { FirebaseFirestore.getInstance() } catch (e: Exception) { null }

    fun getTasksFlow(userId: String): Flow<List<TaskItem>> = callbackFlow {
        if (userId.isEmpty()) {
            trySend(getSeedTasks())
            awaitClose { }
            return@callbackFlow
        }

        val dbInstance = db ?: return@callbackFlow
        val ref = dbInstance.getReference("users").child(userId).child("tasks")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tasks = mutableListOf<TaskItem>()
                for (child in snapshot.children) {
                    val task = child.getValue(TaskItem::class.java)
                    if (task != null) {
                        tasks.add(task)
                    }
                }
                if (tasks.isEmpty()) {
                    seedInitialTasks(userId)
                    trySend(getSeedTasks(userId))
                } else {
                    trySend(tasks)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                recordException(error.toException())
                trySend(getSeedTasks(userId))
            }
        }

        ref.addValueEventListener(listener)
        awaitClose {
            ref.removeEventListener(listener)
        }
    }

    fun addTask(userId: String, task: TaskItem, onResult: (Boolean, String?) -> Unit) {
        try {
            val dbInstance = db ?: throw Exception("Firebase Database not initialized")
            val ref = dbInstance.getReference("users").child(userId).child("tasks")
            val taskId = if (task.id.isEmpty()) ref.push().key ?: System.currentTimeMillis().toString() else task.id
            task.id = taskId
            task.userId = userId

            ref.child(taskId).setValue(task)
                .addOnSuccessListener { 
                    syncTaskToFirestore(userId, task)
                    onResult(true, null) 
                }
                .addOnFailureListener { e ->
                    recordException(e)
                    onResult(false, e.localizedMessage)
                }
        } catch (e: Exception) {
            recordException(e)
            onResult(false, e.localizedMessage)
        }
    }

    fun toggleTaskCompletion(userId: String, task: TaskItem, onResult: (Boolean) -> Unit = {}) {
        try {
            val dbInstance = db ?: throw Exception("Firebase Database not initialized")
            val updatedCompleted = !task.isCompleted
            task.isCompleted = updatedCompleted

            if (userId.isNotEmpty() && task.id.isNotEmpty()) {
                val ref = dbInstance.getReference("users").child(userId).child("tasks").child(task.id)
                ref.child("isCompleted").setValue(updatedCompleted)
                    .addOnCompleteListener { 
                        updateTaskCompletionInFirestore(userId, task.id, updatedCompleted)
                        onResult(it.isSuccessful) 
                    }
            } else {
                onResult(true)
            }
        } catch (e: Exception) {
            recordException(e)
            onResult(false)
        }
    }

    fun deleteTask(userId: String, taskId: String, onResult: (Boolean) -> Unit = {}) {
        try {
            val dbInstance = db ?: throw Exception("Firebase Database not initialized")
            if (userId.isNotEmpty() && taskId.isNotEmpty()) {
                dbInstance.getReference("users").child(userId).child("tasks").child(taskId)
                    .removeValue()
                    .addOnCompleteListener { 
                        deleteTaskFromFirestore(userId, taskId)
                        onResult(it.isSuccessful) 
                    }
            } else {
                onResult(true)
            }
        } catch (e: Exception) {
            recordException(e)
            onResult(false)
        }
    }

    fun seedInitialTasks(userId: String) {
        val dbInstance = db ?: return
        if (userId.isEmpty()) return
        val seeds = getSeedTasks(userId)
        val ref = dbInstance.getReference("users").child(userId).child("tasks")
        for (task in seeds) {
            ref.child(task.id).setValue(task)
            syncTaskToFirestore(userId, task)
        }
    }

    // Cloud Firestore Sync Helpers
    private fun syncTaskToFirestore(userId: String, task: TaskItem) {
        try {
            if (userId.isEmpty() || task.id.isEmpty()) return
            firestore?.collection("users")
                ?.document(userId)
                ?.collection("tasks")
                ?.document(task.id)
                ?.set(task, SetOptions.merge())
                ?.addOnFailureListener { recordException(it) }
        } catch (e: Exception) {
            recordException(e)
        }
    }

    private fun updateTaskCompletionInFirestore(userId: String, taskId: String, isCompleted: Boolean) {
        try {
            if (userId.isEmpty() || taskId.isEmpty()) return
            firestore?.collection("users")
                ?.document(userId)
                ?.collection("tasks")
                ?.document(taskId)
                ?.update("isCompleted", isCompleted)
                ?.addOnFailureListener { recordException(it) }
        } catch (e: Exception) {
            recordException(e)
        }
    }

    private fun deleteTaskFromFirestore(userId: String, taskId: String) {
        try {
            if (userId.isEmpty() || taskId.isEmpty()) return
            firestore?.collection("users")
                ?.document(userId)
                ?.collection("tasks")
                ?.document(taskId)
                ?.delete()
                ?.addOnFailureListener { recordException(it) }
        } catch (e: Exception) {
            recordException(e)
        }
    }

    fun getSeedTasks(userId: String = ""): List<TaskItem> = listOf(
        TaskItem("task_1", "Tập thể dục 30 phút", "Cuộc sống", "06:30", isCompleted = true, userId = userId),
        TaskItem("task_2", "Nộp bài tập Lập trình di động", "Học tập", "09:00", isCompleted = true, userId = userId),
        TaskItem("task_3", "Ôn chương 3 – Cấu trúc dữ liệu", "Học tập", "14:00", isCompleted = false, userId = userId),
        TaskItem("task_4", "Đi chợ mua đồ cho tuần", "Cuộc sống", "17:30", isCompleted = false, userId = userId)
    )

    private fun recordException(e: Exception) {
        try {
            FirebaseCrashlytics.getInstance().recordException(e)
        } catch (_: Exception) {}
    }
}
