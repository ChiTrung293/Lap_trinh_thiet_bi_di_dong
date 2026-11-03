package com.example.firebase.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore

data class TaskItem(
    val id: String = "",
    val title: String = "",
    val isCompleted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

class FirestoreRepository {

    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    fun syncTaskToFirestore(userId: String, task: TaskItem) {
        if (userId.isEmpty() || task.id.isEmpty()) return
        try {
            firestore.collection("users")
                .document(userId)
                .collection("tasks")
                .document(task.id)
                .set(task)
                .addOnSuccessListener {
                    Log.d(TAG, "Task synced to Firestore: ${task.id}")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error syncing task to Firestore", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Firestore sync", e)
        }
    }

    fun deleteTaskFromFirestore(userId: String, taskId: String) {
        if (userId.isEmpty() || taskId.isEmpty()) return
        try {
            firestore.collection("users")
                .document(userId)
                .collection("tasks")
                .document(taskId)
                .delete()
                .addOnSuccessListener {
                    Log.d(TAG, "Task deleted from Firestore: $taskId")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error deleting task from Firestore", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error deleting from Firestore", e)
        }
    }

    companion object {
        private const val TAG = "FirestoreRepository"
    }
}
