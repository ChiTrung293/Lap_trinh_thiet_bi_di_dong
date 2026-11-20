package com.example.uth_todo.data.firebase

import android.net.Uri
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.storage.FirebaseStorage

class FirebaseStorageManager {

    private val storage: FirebaseStorage? get() = try { FirebaseStorage.getInstance() } catch (e: Exception) { null }

    fun uploadAvatar(userId: String, imageUri: Uri, onResult: (Boolean, String?) -> Unit) {
        try {
            val storageInstance = storage ?: throw Exception("Firebase Storage not initialized")
            val ref = storageInstance.reference.child("avatars/$userId/profile.jpg")
            ref.putFile(imageUri)
                .continueWithTask { task ->
                    if (!task.isSuccessful) {
                        task.exception?.let { throw it }
                    }
                    ref.downloadUrl
                }
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val downloadUri = task.result.toString()
                        onResult(true, downloadUri)
                    } else {
                        task.exception?.let { recordException(it) }
                        onResult(false, task.exception?.localizedMessage)
                    }
                }
        } catch (e: Exception) {
            recordException(e)
            onResult(false, e.localizedMessage)
        }
    }

    fun uploadTaskAttachment(userId: String, taskId: String, fileUri: Uri, onResult: (Boolean, String?) -> Unit) {
        try {
            val storageInstance = storage ?: throw Exception("Firebase Storage not initialized")
            val ref = storageInstance.reference.child("task_attachments/$userId/$taskId.jpg")
            ref.putFile(fileUri)
                .continueWithTask { task ->
                    if (!task.isSuccessful) {
                        task.exception?.let { throw it }
                    }
                    ref.downloadUrl
                }
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        onResult(true, task.result.toString())
                    } else {
                        task.exception?.let { recordException(it) }
                        onResult(false, task.exception?.localizedMessage)
                    }
                }
        } catch (e: Exception) {
            recordException(e)
            onResult(false, e.localizedMessage)
        }
    }

    private fun recordException(e: Exception) {
        try {
            FirebaseCrashlytics.getInstance().recordException(e)
        } catch (_: Exception) {}
    }
}
